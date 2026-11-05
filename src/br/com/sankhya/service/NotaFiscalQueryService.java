package br.com.sankhya.service;

import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;

/**
 * Consultas complementares da nota: relatório formatado (NURFE) e XML da NF-e.
 *
 * <p><strong>Compatibilidade:</strong> Sankhya OM 4.35b128</p>
 *
 * @author Felipe Lopes (felipe.lopes@sankhya.com.br)
 * @since 05/08/2026
 */
public class NotaFiscalQueryService {

    /**
     * Relatório formatado do modelo de nota da TOP (TGFCAB → TGFTOP → TGFMON).
     *
     * @return NURFE, ou null se a TOP/modelo não tiver relatório.
     */
    public BigDecimal buscarNumeroRelatorio(BigDecimal nuNota) throws Exception {
        return JdbcUtil.comSessao(jdbc -> JdbcUtil.primeiro(jdbc,
                "SELECT MON.NURFE "
                        + "  FROM TGFCAB CAB "
                        + "  JOIN TGFTOP TOP ON CAB.CODTIPOPER = TOP.CODTIPOPER "
                        + "                 AND CAB.DHTIPOPER = TOP.DHALTER "
                        + "  JOIN TGFMON MON ON TOP.CODMODNF = MON.CODMODNF "
                        + " WHERE CAB.NUNOTA = :NUNOTA",
                JdbcUtil.params("NUNOTA", nuNota),
                rs -> rs.getBigDecimal("NURFE")));
    }

    /**
     * XML da NF-e (TGFNFE).
     *
     * @return O XML, ou null se a nota ainda não tiver XML (ex.: não transmitida).
     */
    public String buscarXml(BigDecimal nuNota) throws Exception {
        return JdbcUtil.comSessao(jdbc -> JdbcUtil.primeiro(jdbc,
                "SELECT XML FROM TGFNFE WHERE NUNOTA = :NUNOTA",
                JdbcUtil.params("NUNOTA", nuNota),
                rs -> rs.getString("XML")));
    }
}
