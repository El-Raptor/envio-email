package br.com.sankhya.service;

import br.com.sankhya.model.ModeloEmail;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;

/**
 * Busca modelos de e-mail na TSIMEM.
 *
 * <p><strong>Compatibilidade:</strong> Sankhya OM 4.35b128</p>
 *
 * @author Felipe Lopes (felipe.lopes@sankhya.com.br)
 * @since 05/08/2026
 */
public class ModeloEmailQueryService {

    /** Código do modelo fixo usado pelo evento de aprovação de nota (6). */
    public static final BigDecimal COD_MODELO_FIXO = new BigDecimal(6);

    /** Busca o modelo fixo ({@link #COD_MODELO_FIXO}). */
    public ModeloEmail buscarModelo() throws Exception {
        return buscarModelo(COD_MODELO_FIXO);
    }

    /**
     * @param codModelo Código do modelo (TSIMEM.CODMODELO).
     * @return O modelo, ou null se não existir.
     */
    public ModeloEmail buscarModelo(BigDecimal codModelo) throws Exception {
        if (codModelo == null)
            throw new IllegalArgumentException("CODMODELO não informado.");

        return JdbcUtil.comSessao(jdbc -> JdbcUtil.primeiro(jdbc,
                "SELECT ASSUNTO, CONTEUDO, CODSMTP, CODUSUREMET FROM TSIMEM WHERE CODMODELO = :CODMODELO",
                JdbcUtil.params("CODMODELO", codModelo),
                rs -> new ModeloEmail(
                        rs.getString("ASSUNTO"),
                        rs.getString("CONTEUDO"),
                        rs.getBigDecimal("CODSMTP"),
                        rs.getBigDecimal("CODUSUREMET"))));
    }
}
