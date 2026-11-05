package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.model.NotaFiscalDados;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;

/** Cabeçalho da nota (TGFCAB). */
public class NotaRepository {

    /** Dados básicos da nota (empresa, parceiro, usuário), ou null se a nota não existir. */
    public NotaFiscalDados buscarDados(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        return JdbcUtil.primeiro(jdbc,
                "SELECT NUNOTA, CODUSU, CODPARC, CODEMP FROM TGFCAB WHERE NUNOTA = :NUNOTA",
                JdbcUtil.params("NUNOTA", nuNota),
                rs -> new NotaFiscalDados(
                        rs.getBigDecimal("NUNOTA"),
                        rs.getBigDecimal("CODUSU"),
                        rs.getBigDecimal("CODPARC"),
                        rs.getBigDecimal("CODEMP")));
    }
}
