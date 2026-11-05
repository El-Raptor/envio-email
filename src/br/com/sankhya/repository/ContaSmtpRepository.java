package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;

/** Contas SMTP (TSISMTP). */
public class ContaSmtpRepository {

    /** Conta marcada como padrão (PADRAO = 'S'), ou null se não houver. */
    public BigDecimal buscarContaPadrao(JdbcWrapper jdbc) throws Exception {
        return JdbcUtil.primeiro(jdbc,
                "SELECT CODSMTP FROM TSISMTP WHERE PADRAO = 'S'",
                JdbcUtil.params(),
                rs -> rs.getBigDecimal("CODSMTP"));
    }
}
