package br.com.sankhya.service.fonte;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.ParametroEnvioService;
import br.com.sankhya.repository.LaudoRepository;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Termo de conformidade dos itens da nota: anexo do laudo mais recente de cada item
 * (TSIANX, NOMEINSTANCIA = 'CabecalhoLaudo', PKREGISTRO = "{NUCLL}_CabecalhoLaudo").
 */
public class TermoConformidadeFonteAnexo implements FonteAnexoNota {

    private static final String INSTANCIA = "CabecalhoLaudo";
    /** Limite de itens por cláusula IN (Oracle aceita até 1000). */
    private static final int TAMANHO_LOTE = 500;

    private final LaudoRepository laudoRepository;
    private final LeitorAnexoSistema leitor;

    public TermoConformidadeFonteAnexo(LaudoRepository laudoRepository, LeitorAnexoSistema leitor) {
        this.laudoRepository = laudoRepository;
        this.leitor = leitor;
    }

    /** Habilitada por AD_TCPPAR.ANEXO_REGAMOSTRA = 'S'. */
    @Override
    public boolean habilitada(ParametroEnvioService parametro) {
        return parametro != null && parametro.isAnexoRegistroAmostra();
    }

    @Override
    public List<ArquivoAnexo> buscar(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        List<BigDecimal> laudos = laudoRepository.listarUltimoLaudoPorItem(jdbc, nuNota);
        Log.info(getClass(), "NUNOTA=" + nuNota + " -> laudos (último por item): " + laudos);
        if (laudos.isEmpty())
            return Collections.emptyList();

        List<ArquivoAnexo> termos = new ArrayList<>();
        for (int i = 0; i < laudos.size(); i += TAMANHO_LOTE) {
            List<BigDecimal> lote = laudos.subList(i, Math.min(i + TAMANHO_LOTE, laudos.size()));

            Object[] pks = new Object[lote.size()];
            for (int j = 0; j < lote.size(); j++)
                pks[j] = lote.get(j).toPlainString() + "_" + INSTANCIA;

            Map<String, Object> params = new LinkedHashMap<>();
            params.put("INSTANCIA", INSTANCIA);
            String filtro = "NOMEINSTANCIA = :INSTANCIA AND PKREGISTRO IN ("
                    + JdbcUtil.clausulaIn("PK", pks, params) + ")";
            termos.addAll(leitor.ler(jdbc, filtro, params));
        }
        return termos;
    }
}
