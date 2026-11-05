package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Laudos (TGACLL / CabecalhoLaudo) dos itens da nota, pelo lote:
 * TGFITE.CONTROLE → TGFRAM (Registro de Amostras) → TGACLL.
 */
public class LaudoRepository {

    /**
     * NUCLL do laudo mais recente (maior NUCLL) de cada item da nota, sem repetição.
     * Itens sem lote (CONTROLE vazio) são ignorados.
     */
    public List<BigDecimal> listarUltimoLaudoPorItem(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        // Filtro do lote em Java: ' ' / '' / NULL se comportam diferente no Oracle e no SQL Server
        List<Object[]> linhas = JdbcUtil.listar(jdbc,
                "SELECT ITE.SEQUENCIA, ITE.CONTROLE, CLL.NUCLL "
                        + "  FROM TGFITE ITE "
                        + "  JOIN TGFRAM RAM ON RAM.CONTROLE = ITE.CONTROLE "
                        + "                 AND RAM.CODPROD = ITE.CODPROD "
                        + "  JOIN TGACLL CLL ON CLL.NURAM = RAM.NURAM "
                        + " WHERE ITE.NUNOTA = :NUNOTA",
                JdbcUtil.params("NUNOTA", nuNota),
                rs -> new Object[]{rs.getBigDecimal("SEQUENCIA"), rs.getString("CONTROLE"), rs.getBigDecimal("NUCLL")});

        Map<BigDecimal, BigDecimal> ultimoPorItem = new LinkedHashMap<>();
        for (Object[] linha : linhas) {
            String controle = (String) linha[1];
            BigDecimal nuCll = (BigDecimal) linha[2];
            if (controle == null || controle.trim().isEmpty() || nuCll == null) continue;

            BigDecimal sequencia = (BigDecimal) linha[0];
            BigDecimal atual = ultimoPorItem.get(sequencia);
            if (atual == null || nuCll.compareTo(atual) > 0)
                ultimoPorItem.put(sequencia, nuCll);
        }
        return new ArrayList<>(new LinkedHashSet<>(ultimoPorItem.values()));
    }
}
