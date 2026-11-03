package br.com.sankhya;

import br.com.sankhya.extensions.actionbutton.AcaoRotinaJava;
import br.com.sankhya.extensions.actionbutton.ContextoAcao;
import br.com.sankhya.extensions.actionbutton.Registro;
import br.com.sankhya.jape.core.JapeSession;
import br.com.sankhya.model.Anexo;
import br.com.sankhya.model.ModeloEmail;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.service.AnexoNotaService;
import br.com.sankhya.service.AnexoService;
import br.com.sankhya.service.EmailService;
import br.com.sankhya.service.MontadorModeloEmail;

import java.math.BigDecimal;
import java.util.List;

/**
 * Botão de Ação de envio de e-mail (tela AD_TCPEDE).
 *
 * Responsável só pela interação com a tela: lê o registro selecionado, delega
 * a montagem do modelo ({@link MontadorModeloEmail}), a cópia/busca dos anexos
 * e o envio, e devolve a mensagem ao usuário.
 *
 * @author Felipe Salles Lopes (felipe.lopes@sankhya.com.br)
 */
public class BotaoEnviaEmail implements AcaoRotinaJava {

    private final MontadorModeloEmail montadorModelo = new MontadorModeloEmail();
    private final AnexoNotaService anexoNotaService = new AnexoNotaService();
    private final AnexoService anexoService = new AnexoService();
    private final EmailService emailService = new EmailService();

    @Override
    public void doAction(ContextoAcao ctx) throws Exception {
        JapeSession.SessionHandle hnd = null;

        try {
            hnd = JapeSession.open();

            // 1. Lê e valida o registro selecionado
            SolicitacaoEnvioEmail solicitacao = lerSolicitacao(ctx);

            // 2. Modelo: TSIMEM ou registro + SMTP + variáveis &{...} interpretadas
            ModeloEmail modelo = montadorModelo.montar(solicitacao);

            // 3. Anexos: copia os da nota vinculada e lê todos os do envio
            int anexosCopiados = anexoNotaService.copiarAnexosDoEnvio(solicitacao.getNuEnvio());
            List<Anexo> anexos = anexoService.buscarAnexos(solicitacao.getNuEnvio());

            // 4. Envio via API nativa (FilaMsgUtil)
            emailService.enviarEmail(solicitacao.getDestinatarios(), modelo, anexos);

            ctx.setMensagemRetorno("E-mail enviado com sucesso! Anexos: " + anexos.size()
                    + (anexosCopiados > 0 ? " (" + anexosCopiados + " copiado(s) da nota)" : ""));

        } catch (Exception e) {
            e.printStackTrace(); // server.log
            throw new Exception(e.getMessage());
        } finally {
            JapeSession.close(hnd);
        }
    }

    private SolicitacaoEnvioEmail lerSolicitacao(ContextoAcao ctx) throws Exception {
        Registro[] linhas = ctx.getLinhas();
        if (linhas == null || linhas.length == 0)
            throw new Exception("Erro: Nenhum registro selecionado para envio.");
        Registro registro = linhas[0];

        BigDecimal nuEnvio = (BigDecimal) registro.getCampo("NUENVIO");
        if (nuEnvio == null)
            throw new Exception("Erro de validação: O campo NUENVIO está nulo no registro selecionado.");

        String destinatarios = (String) registro.getCampo("DESTINATARIO");
        if (destinatarios == null || destinatarios.trim().isEmpty())
            throw new Exception("Erro de validação: O destinatário não foi informado.");

        return new SolicitacaoEnvioEmail(
                nuEnvio,
                (BigDecimal) registro.getCampo("NUNOTA"),
                (BigDecimal) registro.getCampo("CODMODELO"),
                (String) registro.getCampo("ASSUNTO"),
                (String) registro.getCampo("CORPO"),
                destinatarios.trim());
    }
}