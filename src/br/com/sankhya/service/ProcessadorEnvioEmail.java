package br.com.sankhya.service;

import br.com.sankhya.model.Anexo;
import br.com.sankhya.model.ModeloEmail;
import br.com.sankhya.model.ParametroEnvioService;
import br.com.sankhya.model.ResultadoEnvioEmail;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.EnvioEmailRepository;
import br.com.sankhya.repository.ParametroEnvioRepository;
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
 * 3. conforme os flags do parâmetro, monta os anexos na AD_TCPANX:
 *    ANEXO_NOTA (anexos da nota), ANEXO_REGAMOSTRA (termo de conformidade),
 *    NOTA (PDF/XML da nota fiscal), NURFE (relatório adicional com o NUNOTA),
 *    BOLETO (ainda não implementado);
 * 4. envia com todos os anexos do envio (FilaMsgUtil);
 * 5. marca o envio como Enviado.
 *
 * Envio sem parâmetro (NUPAR vazio) só leva os anexos já gravados manualmente na AD_TCPANX.
 *
 * Não controla transação: quem chama decide (o botão usa a da tela; a ação agendada,
 * uma por envio).
 */
public class ProcessadorEnvioEmail {

    private final MontadorModeloEmail montadorModelo;
    private final AnexoNotaService anexoNotaService;
    private final AnexoService anexoService;
    private final EmailService emailService;
    private final EnvioEmailRepository envioRepository;
    private final ParametroEnvioRepository parametroRepository;
    private final DocumentosNotaEnvioService documentosNotaService;
    private final RelatorioAdicionalEnvioService relatorioAdicionalService;

    public ProcessadorEnvioEmail() {
        this(new MontadorModeloEmail(), new AnexoNotaService(), new AnexoService(),
                new EmailService(), new EnvioEmailRepository(), new ParametroEnvioRepository(),
                new DocumentosNotaEnvioService(), new RelatorioAdicionalEnvioService());
    }

    public ProcessadorEnvioEmail(MontadorModeloEmail montadorModelo, AnexoNotaService anexoNotaService,
                                 AnexoService anexoService, EmailService emailService,
                                 EnvioEmailRepository envioRepository,
                                 ParametroEnvioRepository parametroRepository,
                                 DocumentosNotaEnvioService documentosNotaService,
                                 RelatorioAdicionalEnvioService relatorioAdicionalService) {
        this.montadorModelo = montadorModelo;
        this.anexoNotaService = anexoNotaService;
        this.anexoService = anexoService;
        this.emailService = emailService;
        this.envioRepository = envioRepository;
        this.parametroRepository = parametroRepository;
        this.documentosNotaService = documentosNotaService;
        this.relatorioAdicionalService = relatorioAdicionalService;
    }

    public ResultadoEnvioEmail processar(SolicitacaoEnvioEmail solicitacao) throws Exception {
        if (solicitacao.getNuEnvio() == null)
            throw new Exception("NUENVIO não informado.");
        if (!StringUtils.isNotEmpty(solicitacao.getDestinatarios()))
            throw new Exception("O destinatário não foi informado (NUENVIO " + solicitacao.getNuEnvio() + ").");

        ParametroEnvioService parametro = carregarParametro(solicitacao);
        ModeloEmail modelo = montadorModelo.montar(solicitacao, parametro);

        // Cópia antes da geração: a NF gerada substitui uma versão antiga de mesmo nome
        // que tenha vindo dos anexos da nota.
        int copiados = anexoNotaService.copiarAnexos(solicitacao, parametro);
        int gerados = documentosNotaService.anexarSeHabilitado(solicitacao, parametro)
                + relatorioAdicionalService.anexarSeConfigurado(solicitacao, parametro);

        if (parametro != null && parametro.isEnviarBoleto())
            Log.info(getClass(), "NUENVIO=" + solicitacao.getNuEnvio() + ": BOLETO = 'S', mas o envio de boleto ainda não foi implementado.");

        List<Anexo> anexos = anexoService.buscarAnexos(solicitacao.getNuEnvio());

        emailService.enviarEmail(solicitacao.getDestinatarios(), modelo, anexos);

        JdbcUtil.comSessao(jdbc -> {
            envioRepository.marcarEnviado(jdbc, solicitacao.getNuEnvio());
            return null;
        });

        return new ResultadoEnvioEmail(anexos.size(), copiados, gerados);
    }

    /** NUPAR vazio → null (envio sem parâmetro). NUPAR que não existe na AD_TCPPAR → erro. */
    private ParametroEnvioService carregarParametro(SolicitacaoEnvioEmail solicitacao) throws Exception {
        if (solicitacao.getNuPar() == null)
            return null;

        ParametroEnvioService parametro = JdbcUtil.comSessao(jdbc -> parametroRepository.buscar(jdbc, solicitacao.getNuPar()));
        if (parametro == null)
            throw new Exception("Parâmetro de envio " + solicitacao.getNuPar() + " não encontrado na AD_TCPPAR.");
        return parametro;
    }
}
