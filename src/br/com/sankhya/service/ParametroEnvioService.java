package br.com.sankhya.service;

import br.com.sankhya.model.ParametroEnvioModel;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.ParametroEnvioRepository;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;

/**
 * Regras de obtenção do parâmetro de envio (AD_TCPPAR) vinculado ao envio (AD_TCPEDE.NUPAR).
 *
 * - NUPAR vazio → null (envio sem parâmetro: só os anexos manuais da AD_TCPANX);
 * - NUPAR que não existe na AD_TCPPAR → erro.
 */
public class ParametroEnvioService {

    private final ParametroEnvioRepository repository;

    public ParametroEnvioService() {
        this(new ParametroEnvioRepository());
    }

    public ParametroEnvioService(ParametroEnvioRepository repository) {
        this.repository = repository;
    }

    /** Parâmetro do envio, ou null se o envio não tiver NUPAR. */
    public ParametroEnvioModel carregar(SolicitacaoEnvioEmail solicitacao) throws Exception {
        return carregar(solicitacao.getNuPar());
    }

    /** Parâmetro pelo NUPAR, ou null se nuPar for null. */
    public ParametroEnvioModel carregar(BigDecimal nuPar) throws Exception {
        if (nuPar == null)
            return null;

        ParametroEnvioModel parametro = JdbcUtil.comSessao(jdbc -> repository.buscar(jdbc, nuPar));
        if (parametro == null)
            throw new Exception("Parâmetro de envio " + nuPar + " não encontrado na AD_TCPPAR.");
        return parametro;
    }
}
