package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.model.ParametroEnvioService;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;

/** Parâmetros de envio de e-mail (AD_TCPPAR). */
public class ParametroEnvioRepository {

    /** Parâmetro pelo NUPAR, ou null se não existir. */
    public ParametroEnvioService buscar(JdbcWrapper jdbc, BigDecimal nuPar) throws Exception {
        return JdbcUtil.primeiro(jdbc,
                "SELECT NUPAR, DESCRPAR, CODMODELO, BOLETO, NOTA, ANEXO_REGAMOSTRA, ANEXO_NOTA, NURFE "
                        + "  FROM AD_TCPPAR "
                        + " WHERE NUPAR = :NUPAR",
                JdbcUtil.params("NUPAR", nuPar),
                rs -> new ParametroEnvioService(
                        rs.getBigDecimal("NUPAR"),
                        rs.getString("DESCRPAR"),
                        rs.getBigDecimal("CODMODELO"),
                        sim(rs.getString("BOLETO")),
                        sim(rs.getString("NOTA")),
                        sim(rs.getString("ANEXO_REGAMOSTRA")),
                        sim(rs.getString("ANEXO_NOTA")),
                        rs.getBigDecimal("NURFE")));
    }

    private static boolean sim(String valor) {
        return "S".equalsIgnoreCase(valor == null ? null : valor.trim());
    }
}
