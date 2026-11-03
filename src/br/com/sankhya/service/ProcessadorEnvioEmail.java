package br.com.sankhya.service;

import br.com.sankhya.model.Anexo;
import br.com.sankhya.model.ModeloEmail;
import br.com.sankhya.model.ResultadoEnvioEmail;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.EnvioEmailRepository;
import br.com.sankhya.util.JdbcUtil;
import com.sankhya.util.StringUtils;

import java.util.List;

/**
 * Fluxo completo de um envio de e-mail da AD_TCPEDE, compartilhado pelo botão de ação
 * e pela ação agendada:
 * 1. monta o modelo (TSIMEM ou o próprio envio, SMTP e variáveis &{...});
 * 2. copia os anexos da nota vinculada para a AD_TCPANX;
 * 3. envia com todos os anexos do envio (FilaMsgUtil);
 * 4. marca o envio como Enviado.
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

    public ProcessadorEnvioEmail() {
        this(new MontadorModeloEmail(), new AnexoNotaService(), new AnexoService(),
                new EmailService(), new EnvioEmailRepository());
    }

    public ProcessadorEnvioEmail(MontadorModeloEmail montadorModelo, AnexoNotaService anexoNotaService,
                                 AnexoService anexoService, EmailService emailService,
                                 EnvioEmailRepository envioRepository) {
        this.montadorModelo = montadorModelo;
        this.anexoNotaService = anexoNotaService;
        this.anexoService = anexoService;
        this.emailService = emailService;
        this.envioRepository = envioRepository;
    }

    public ResultadoEnvioEmail processar(SolicitacaoEnvioEmail solicitacao) throws Exception {
        if (solicitacao.getNuEnvio() == null)
            throw new Exception("NUENVIO não informado.");
        if (!StringUtils.isNotEmpty(solicitacao.getDestinatarios()))
            throw new Exception("O destinatário não foi informado (NUENVIO " + solicitacao.getNuEnvio() + ").");

        ModeloEmail modelo = montadorModelo.montar(solicitacao);

        int copiados = anexoNotaService.copiarAnexosDoEnvio(solicitacao.getNuEnvio());
        List<Anexo> anexos = anexoService.buscarAnexos(solicitacao.getNuEnvio());

        emailService.enviarEmail(solicitacao.getDestinatarios(), modelo, anexos);

        JdbcUtil.comSessao(jdbc -> {
            envioRepository.marcarEnviado(jdbc, solicitacao.getNuEnvio());
            return null;
        });

        return new ResultadoEnvioEmail(anexos.size(), copiados);
    }
}