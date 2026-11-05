package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;

/** Relatórios formatados (TSIRFE). */
public class RelatorioRepository {

    /**
     * Nome para o anexo do relatório: PREFIXOANEXO ("Nome do anexo para e-mail") ou,
     * se vazio, DESCRICAO. null se o relatório não existir ou não tiver nenhum dos dois.
     */
    public String buscarNomeAnexo(JdbcWrapper jdbc, BigDecimal nuRfe) throws Exception {
        return JdbcUtil.primeiro(jdbc,
                "SELECT PREFIXOANEXO, DESCRICAO FROM TSIRFE WHERE NURFE = :NURFE",
                JdbcUtil.params("NURFE", nuRfe),
                rs -> {
                    String prefixo = rs.getString("PREFIXOANEXO");
                    if (prefixo != null && !prefixo.trim().isEmpty()) return prefixo.trim();
                    String descricao = rs.getString("DESCRICAO");
                    return descricao != null && !descricao.trim().isEmpty() ? descricao.trim() : null;
                });
    }
}
