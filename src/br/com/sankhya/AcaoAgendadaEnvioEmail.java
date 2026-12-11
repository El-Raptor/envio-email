package br.com.sankhya;

import br.com.sankhya.jape.core.JapeSession;
import br.com.sankhya.jape.util.JapeSessionContext;
import br.com.sankhya.modelcore.auth.AuthenticationInfo;
import br.com.sankhya.model.ResultadoEnvioEmail;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.EnvioEmailRepository;
import br.com.sankhya.service.ProcessadorEnvioEmail;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;
import com.sankhya.util.ExceptionNavigator;
import org.cuckoo.core.ScheduledAction;
import org.cuckoo.core.ScheduledActionContext;

import java.math.BigDecimal;
import java.util.List;

/**
 * Ação agendada: envia os e-mails pendentes da AD_TCPEDE (STATUSENVIO = 'P' ou vazio),
 * com o mesmo fluxo do botão de ação ({@link ProcessadorEnvioEmail}).
 *
 * Transação: o agendador do Sankhya já executa o onTime dentro de uma transação
 * (DefaultSchedulerEnvironment.runWithTransaction), e a JAPE não permite abrir outra
 * dentro dela ("Já existe uma transação em andamento"). Por isso todos os envios da
 * execução rodam na transação do agendador, que faz o commit ao final.
 *
 * Envio com falha fica com STATUSENVIO = 'R' e a mensagem em MSGERRO; os demais seguem.
 * Para tentar de novo, volte o STATUSENVIO para 'P'.
 */
public class AcaoAgendadaEnvioEmail implements ScheduledAction {

    /**
     * Usuário em nome de quem a ação agendada roda. As rotinas nativas de boleto e relatório
     * exigem um usuário autenticado (AuthenticationInfo), que não existe no agendador.
     * 0 = SUP. Troque por um usuário de integração, se preferir.
     */
    private static final BigDecimal CODUSU_EXECUCAO = BigDecimal.ZERO;
    private static final String NOMEUSU_EXECUCAO = "SUP";

    /** Máximo de envios por execução, para manter a transação do agendador curta. */
    private static final int MAX_ENVIOS_POR_EXECUCAO = 20;

    private final ProcessadorEnvioEmail processador;
    private final EnvioEmailRepository envioRepository;

    public AcaoAgendadaEnvioEmail() {
        this(new ProcessadorEnvioEmail(), new EnvioEmailRepository());
    }

    public AcaoAgendadaEnvioEmail(ProcessadorEnvioEmail processador, EnvioEmailRepository envioRepository) {
        this.processador = processador;
        this.envioRepository = envioRepository;
    }

    @Override
    public void onTime(ScheduledActionContext ctx) {
        JapeSession.SessionHandle hnd = null;
        int enviados = 0;
        int comErro = 0;

        try {
            hnd = JapeSession.open();
            garantirUsuarioAutenticado();

            List<SolicitacaoEnvioEmail> pendentes = JdbcUtil.comSessao(envioRepository::listarPendentes);
            if (pendentes.isEmpty()) {
                ctx.info("Nenhum envio de e-mail pendente.");
                return;
            }

            int limite = Math.min(pendentes.size(), MAX_ENVIOS_POR_EXECUCAO);
            for (int i = 0; i < limite; i++) {
                if (processar(pendentes.get(i)))
                    enviados++;
                else
                    comErro++;
            }

            ctx.info("Envio de e-mails: " + enviados + " enviado(s), " + comErro + " com erro"
                    + (pendentes.size() > limite ? ", " + (pendentes.size() - limite) + " para a próxima execução." : "."));

        } catch (Exception e) {
            String msg = "Falha geral na ação agendada de envio de e-mails: " + ExceptionNavigator.getLastNotEmptyMessage(e);
            Log.info(getClass(), msg);
            e.printStackTrace();
            ctx.info(msg);
        } finally {
            JapeSession.close(hnd);
        }
    }

    /**
     * Registra um usuário autenticado na thread, quando o agendador não fornece um.
     * Sem isso, o BoletoHelper falha com "Não existe informação de autenticação disponível".
     */
    private void garantirUsuarioAutenticado() {
        try {
            if (AuthenticationInfo.getCurrent() != null)
                return;
        } catch (Exception semUsuario) {
            // getCurrent() lança exceção quando não há usuário: segue para registrar
        }
        AuthenticationInfo auth = new AuthenticationInfo(NOMEUSU_EXECUCAO, CODUSU_EXECUCAO, BigDecimal.ZERO, 0);
        auth.makeCurrent();
        JapeSessionContext.putProperty("usuario_logado", CODUSU_EXECUCAO);
        JapeSessionContext.putProperty("authInfo", auth);
    }

    /** @return true se enviou; false se falhou (e marcou o erro no envio). */
    private boolean processar(SolicitacaoEnvioEmail envio) {
        try {
            ResultadoEnvioEmail resultado = processador.processar(envio);
            Log.info(getClass(), "NUENVIO=" + envio.getNuEnvio() + " enviado. " + resultado.resumo());
            return true;
        } catch (Exception e) {
            String msg = ExceptionNavigator.getLastNotEmptyMessage(e);
            Log.info(getClass(), "NUENVIO=" + envio.getNuEnvio() + " com erro: " + msg);
            e.printStackTrace();
            registrarErro(envio, msg);
            return false;
        }
    }

    private void registrarErro(SolicitacaoEnvioEmail envio, String msg) {
        try {
            JdbcUtil.comSessao(jdbc -> {
                envioRepository.marcarErro(jdbc, envio.getNuEnvio(), msg);
                return null;
            });
        } catch (Exception e) {
            Log.info(getClass(), "Não foi possível registrar o erro do NUENVIO=" + envio.getNuEnvio()
                    + ": " + ExceptionNavigator.getLastNotEmptyMessage(e));
        }
    }
}
