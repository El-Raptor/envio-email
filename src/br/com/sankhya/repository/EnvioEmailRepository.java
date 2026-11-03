package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;
import java.util.List;

/** Acesso à tabela de envios de e-mail (AD_TCPEDE). */
public class EnvioEmailRepository {

    /** NUNOTA vinculado ao envio, ou null se não houver. */
    public BigDecimal buscarNuNota(JdbcWrapper jdbc, BigDecimal nuEnvio) throws Exception {
        return JdbcUtil.primeiro(jdbc,
                "SELECT NUNOTA FROM AD_TCPEDE WHERE NUENVIO = :NUENVIO",
                JdbcUtil.params("NUENVIO", nuEnvio),
                rs -> rs.getBigDecimal("NUNOTA"));
    }

    /** Envios (NUENVIO) vinculados à nota. Nenhum → lista vazia. */
    public List<BigDecimal> listarEnviosDaNota(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        return JdbcUtil.listar(jdbc,
                "SELECT NUENVIO FROM AD_TCPEDE WHERE NUNOTA = :NUNOTA",
                JdbcUtil.params("NUNOTA", nuNota),
                rs -> rs.getBigDecimal("NUENVIO"));
    }
}