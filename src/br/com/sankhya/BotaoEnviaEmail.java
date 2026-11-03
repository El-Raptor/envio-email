package br.com.sankhya;

import br.com.sankhya.extensions.actionbutton.AcaoRotinaJava;
import br.com.sankhya.extensions.actionbutton.ContextoAcao;
import br.com.sankhya.extensions.actionbutton.Registro;
import br.com.sankhya.jape.core.JapeSession;
import br.com.sankhya.model.ResultadoEnvioEmail;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.service.ProcessadorEnvioEmail;

import java.math.BigDecimal;

/**
 * Botão de Ação de envio de e-mail (tela AD_TCPEDE).
 *
 * Responsável só pela interação com a tela: lê o registro selecionado, delega o
 * fluxo ao {@link ProcessadorEnvioEmail} (o mesmo usado pela ação agendada) e
 * devolve a mensagem ao usuário.
 *
 * @author Felipe Salles Lopes (felipe.lopes@sankhya.com.br)
 */
public class BotaoEnviaEmail implements AcaoRotinaJava {

    private final ProcessadorEnvioEmail processador = new ProcessadorEnvioEmail();

    @Override
    public void doAction(ContextoAcao ctx) throws Exception {
        JapeSession.SessionHandle hnd = null;

        try {
            hnd = JapeSession.open();

            ResultadoEnvioEmail resultado = processador.processar(lerSolicitacao(ctx));
            ctx.setMensagemRetorno("E-mail enviado com sucesso! " + resultado.resumo());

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

        return new SolicitacaoEnvioEmail(
                nuEnvio,
                (BigDecimal) registro.getCampo("NUNOTA"),
                (BigDecimal) registro.getCampo("CODMODELO"),
                (String) registro.getCampo("ASSUNTO"),
                (String) registro.getCampo("CORPO"),
                destinatarios != null ? destinatarios.trim() : null);
    }
}