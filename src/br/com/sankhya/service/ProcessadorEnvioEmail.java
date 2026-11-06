package br.com.sankhya.service;

import br.com.sankhya.model.Anexo;
import br.com.sankhya.model.ModeloEmail;
import br.com.sankhya.model.ParametroEnvioModel;
import br.com.sankhya.model.ResultadoEnvioEmail;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.AnexoEnvioRepository;
import br.com.sankhya.repository.EnvioEmailRepository;
import br.com.sankhya.service.documento.BoletoEnvioService;
import br.com.sankhya.service.documento.DocumentosNotaEnvioService;
import br.com.sankhya.service.documento.RelatorioAdicionalEnvioService;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;
import com.sankhya.util.StringUtils;

import java.util.List;

/**
 * Fluxo completo de um envio de e-mail da AD_TCPEDE, compartilhado pelo botão de ação
 * e pela ação agendada:
 * 1. carrega o parâmetro do envio (AD_TCPEDE.NUPAR → AD_TCPPAR);
 * 2. monta o modelo (modelo do parâmetro ou o próprio envio, SMTP e variáveis &{...});
 * 3. remove da AD_TCPANX os anexos automáticos de execuções anteriores (AUTOMATICO = 'S'),
 *    para o envio levar só o que o parâmetro permite agora; os anexos manuais ficam;
 * 4. conforme os flags do parâmetro, monta os anexos na AD_TCPANX:
 *    ANEXO_NOTA (anexos da nota), ANEXO_REGAMOSTRA (termo de conformidade),
 *    NOTA (PDF/XML da nota fiscal), NURFE (relatório adicional com o NUNOTA),
 *    BOLETO (PDF dos boletos da nota);
 * 5. envia com todos os anexos do envio (FilaMsgUtil);
 * 6. marca o envio como Enviado.
 *
 * Envio sem parâmetro (NUPAR vazio) só leva os anexos já gravados manualmente na AD_TCPANX.
 *
 * Não controla transação: roda na transação de quem chama (a do botão ou a do agendador).
 */
public class ProcessadorEnvioEmail {

    private final MontadorModeloEmail montadorModelo;
    private final AnexoNotaService anexoNotaService;
    private final AnexoService anexoService;
    private final EmailService emailService;
    private final EnvioEmailRepository envioRepository;
    private final ParametroEnvioService parametroService;
    private final AnexoEnvioRepository anexoEnvioRepository;
    private final DocumentosNotaEnvioService documentosNotaService;
    private final RelatorioAdicionalEnvioService relatorioAdicionalService;
    private final BoletoEnvioService boletoService;

    public ProcessadorEnvioEmail() {
        this(new MontadorModeloEmail(), new AnexoNotaService(), new AnexoService(),
                new EmailService(), new EnvioEmailRepository(), new ParametroEnvioService(),
                new DocumentosNotaEnvioService(), new RelatorioAdicionalEnvioService(),
                new AnexoEnvioRepository(), new BoletoEnvioService());
    }

    public ProcessadorEnvioEmail(MontadorModeloEmail montadorModelo, AnexoNotaService anexoNotaService,
                                 AnexoService anexoService, EmailService emailService,
                                 EnvioEmailRepository envioRepository,
                                 ParametroEnvioService parametroService,
                                 DocumentosNotaEnvioService documentosNotaService,
                                 RelatorioAdicionalEnvioService relatorioAdicionalService,
                                 AnexoEnvioRepository anexoEnvioRepository,
                                 BoletoEnvioService boletoService) {
        this.montadorModelo = montadorModelo;
        this.anexoNotaService = anexoNotaService;
        this.anexoService = anexoService;
        this.emailService = emailService;
        this.envioRepository = envioRepository;
        this.parametroService = parametroService;
        this.documentosNotaService = documentosNotaService;
        this.relatorioAdicionalService = relatorioAdicionalService;
        this.anexoEnvioRepository = anexoEnvioRepository;
        this.boletoService = boletoService;
    }

    public ResultadoEnvioEmail processar(SolicitacaoEnvioEmail solicitacao) throws Exception {
        if (solicitacao.getNuEnvio() == null)
            throw new Exception("NUENVIO não informado.");
        if (!StringUtils.isNotEmpty(solicitacao.getDestinatarios()))
            throw new Exception("O destinatário não foi informado (NUENVIO " + solicitacao.getNuEnvio() + ").");

        ParametroEnvioModel parametro = parametroService.carregar(solicitacao);
        ModeloEmail modelo = montadorModelo.montar(solicitacao, parametro);

        // Limpa os anexos automáticos anteriores: o envio leva só o que o parâmetro permite agora
        int removidos = JdbcUtil.comSessao(jdbc -> anexoEnvioRepository.excluirAutomaticos(jdbc, solicitacao.getNuEnvio()));
        if (removidos > 0)
            Log.info(getClass(), "NUENVIO=" + solicitacao.getNuEnvio() + ": " + removidos
                    + " anexo(s) automático(s) anterior(es) removido(s).");

        // Cópia antes da geração: a NF gerada substitui uma versão antiga de mesmo nome
        // que tenha vindo dos anexos da nota.
        int copiados = anexoNotaService.copiarAnexos(solicitacao, parametro);
        int gerados = documentosNotaService.anexarSeHabilitado(solicitacao, parametro)
                + relatorioAdicionalService.anexarSeConfigurado(solicitacao, parametro)
                + boletoService.anexarSeHabilitado(solicitacao, parametro);

        List<Anexo> anexos = anexoService.buscarAnexos(solicitacao.getNuEnvio());

        emailService.enviarEmail(solicitacao.getDestinatarios(), modelo, anexos);

        JdbcUtil.comSessao(jdbc -> {
            envioRepository.marcarEnviado(jdbc, solicitacao.getNuEnvio());
            return null;
        });

        return new ResultadoEnvioEmail(anexos.size(), copiados, gerados);
    }
}
