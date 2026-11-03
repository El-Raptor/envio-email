package br.com.sankhya;

import br.com.sankhya.jape.core.JapeSession;
import br.com.sankhya.model.ResultadoEnvioEmail;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.EnvioEmailRepository;
import br.com.sankhya.service.ProcessadorEnvioEmail;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;
import com.sankhya.util.ExceptionNavigator;
import org.cuckoo.core.ScheduledAction;
import org.cuckoo.core.ScheduledActionContext;

import java.util.List;

/**
 * Ação agendada: envia os e-mails pendentes da AD_TCPEDE (STATUSENVIO = 'P' ou vazio),
 * com o mesmo fluxo do botão de ação ({@link ProcessadorEnvioEmail}).
 *
 * Cada envio roda na sua própria transação: falha em um não desfaz os outros.
 * Envio com falha fica com STATUSENVIO = 'R' e a mensagem em MSGERRO; para tentar
 * de novo, volte o STATUSENVIO para 'P'.
 */
public class AcaoAgendadaEnvioEmail implements ScheduledAction {

    /** Máximo de envios por execução, para não prender a ação agendada. */
    private static final int MAX_ENVIOS_POR_EXECUCAO = 50;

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
            // Ação agendada roda fora de requisição: a sessão JAPE precisa ser aberta aqui
            hnd = JapeSession.open();

            List<SolicitacaoEnvioEmail> pendentes = JdbcUtil.comSessao(envioRepository::listarPendentes);
            if (pendentes.isEmpty()) {
                ctx.info("Nenhum envio de e-mail pendente.");
                return;
            }

            int limite = Math.min(pendentes.size(), MAX_ENVIOS_POR_EXECUCAO);
            for (int i = 0; i < limite; i++) {
                if (processarEmTransacao(hnd, pendentes.get(i)))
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

    /** @return true se enviou; false se falhou (e marcou o erro no envio). */
    private boolean processarEmTransacao(JapeSession.SessionHandle hnd, SolicitacaoEnvioEmail envio) {
        try {
            hnd.execWithTX(() -> {
                ResultadoEnvioEmail resultado = processador.processar(envio);
                Log.info(getClass(), "NUENVIO=" + envio.getNuEnvio() + " enviado. " + resultado.resumo());
            });
            return true;
        } catch (Exception e) {
            String msg = ExceptionNavigator.getLastNotEmptyMessage(e);
            Log.info(getClass(), "NUENVIO=" + envio.getNuEnvio() + " com erro: " + msg);
            e.printStackTrace();
            registrarErro(hnd, envio, msg);
            return false;
        }
    }

    /** Grava o erro numa transação própria (a do envio já foi desfeita). */
    private void registrarErro(JapeSession.SessionHandle hnd, SolicitacaoEnvioEmail envio, String msg) {
        try {
            hnd.execWithTX(() -> JdbcUtil.comSessao(jdbc -> {
                envioRepository.marcarErro(jdbc, envio.getNuEnvio(), msg);
                return null;
            }));
        } catch (Exception e) {
            Log.info(getClass(), "Não foi possível registrar o erro do NUENVIO=" + envio.getNuEnvio()
                    + ": " + ExceptionNavigator.getLastNotEmptyMessage(e));
        }
    }
}