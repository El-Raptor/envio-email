package br.com.sankhya.service;

import br.com.sankhya.jape.EntityFacade;
import br.com.sankhya.modelcore.util.AgendamentoRelatorioHelper;
import br.com.sankhya.modelcore.util.EntityFacadeFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Geração de relatórios formatados do Sankhya em PDF.
 *
 * <p><strong>Compatibilidade:</strong> Sankhya OM 4.35b128</p>
 *
 * @author Felipe Lopes (felipe.lopes@sankhya.com.br)
 * @since 05/08/2026
 */
public class RelatorioService {

    /** Nome do parâmetro do relatório da NF-e (modelo de nota da TOP). */
    public static final String PARAM_NUNOTA = "NUNOTA";
    /** Nome do parâmetro do relatório adicional do parâmetro de envio (AD_TCPPAR.NURFE). */
    public static final String PARAM_PK_NUNOTA = "PK_NUNOTA";

    /**
     * Gera o PDF passando a nota no parâmetro {@value #PARAM_NUNOTA} (relatório da NF-e).
     */
    public byte[] gerarPdfSankhya(BigDecimal nuRfe, BigDecimal nuNota, BigDecimal codUsu) throws Exception {
        return gerarPdfSankhya(nuRfe, PARAM_NUNOTA, nuNota, codUsu);
    }

    /**
     * Gera o PDF de um relatório formatado passando a nota no parâmetro informado.
     *
     * @param nuRfe          Relatório formatado (NURFE).
     * @param nomeParametro  Nome do parâmetro da nota no relatório (ex.: "NUNOTA", "PK_NUNOTA").
     * @param nuNota         Número único da nota.
     * @param codUsu         Usuário que gera o relatório.
     */
    public byte[] gerarPdfSankhya(BigDecimal nuRfe, String nomeParametro, BigDecimal nuNota, BigDecimal codUsu)
            throws Exception {
        if (nuRfe == null)
            throw new Exception("Número do relatório (NURFE) não encontrado para a nota " + nuNota);

        List<AgendamentoRelatorioHelper.ParametroRelatorio> params = new ArrayList<>();
        params.add(new AgendamentoRelatorioHelper.ParametroRelatorio(
                nomeParametro, BigDecimal.class.getName(), nuNota));

        EntityFacade dwfFacade = EntityFacadeFactory.getDWFFacade();
        return AgendamentoRelatorioHelper.getPrintableReport(nuRfe, params, codUsu, dwfFacade);
    }
}
