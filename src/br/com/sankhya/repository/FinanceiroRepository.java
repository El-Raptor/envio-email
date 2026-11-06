package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;
import java.util.List;

/** Títulos financeiros (TGFFIN). */
public class FinanceiroRepository {

    /**
     * Títulos a receber em aberto da nota que já têm boleto gerado
     * (NOSSONUM, CODIGOBARRA e LINHADIGITAVEL preenchidos), por vencimento.
     * Mesmo critério da visualização de boleto em PDF do Portal de Vendas.
     */
    public List<BigDecimal> listarTitulosComBoleto(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        // Campos vazios filtrados no Java: '' é NULL no Oracle, mas não no SQL Server
        return JdbcUtil.listar(jdbc,
                "SELECT NUFIN, NOSSONUM, CODIGOBARRA, LINHADIGITAVEL "
                        + "  FROM TGFFIN "
                        + " WHERE NUNOTA = :NUNOTA "
                        + "   AND RECDESP = 1 "
                        + "   AND DHBAIXA IS NULL "
                        + " ORDER BY DTVENC, NUFIN",
                JdbcUtil.params("NUNOTA", nuNota),
                rs -> preenchido(rs.getString("NOSSONUM"))
                        && preenchido(rs.getString("CODIGOBARRA"))
                        && preenchido(rs.getString("LINHADIGITAVEL"))
                        ? rs.getBigDecimal("NUFIN") : null);
    }

    private static boolean preenchido(String valor) {
        return valor != null && !valor.trim().isEmpty();
    }
}
