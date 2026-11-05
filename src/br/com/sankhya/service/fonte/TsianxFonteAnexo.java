package br.com.sankhya.service.fonte;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.ParametroEnvioService;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Anexos do "clipe" (AnexoSistema / TSIANX) do cabeçalho e dos itens da nota.
 * PKREGISTRO: "NUNOTA" (cabeçalho) ou "NUNOTA_..." (itens / sufixo da instância).
 */
public class TsianxFonteAnexo implements FonteAnexoNota {

    private static final String[] INSTANCIAS = {"ItemNota", "CabecalhoNota"};

    private final LeitorAnexoSistema leitor;

    public TsianxFonteAnexo(LeitorAnexoSistema leitor) {
        this.leitor = leitor;
    }

    /** Habilitada por AD_TCPPAR.ANEXO_NOTA = 'S'. */
    @Override
    public boolean habilitada(ParametroEnvioService parametro) {
        return parametro != null && parametro.isAnexoNota();
    }

    @Override
    public List<ArquivoAnexo> buscar(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        Map<String, Object> params = new LinkedHashMap<>();
        String pk = nuNota.toPlainString();
        params.put("PK", pk);
        params.put("PKLIKE", pk + "!_%"); // '_' literal
        String filtro = "NOMEINSTANCIA IN (" + JdbcUtil.clausulaIn("INST", INSTANCIAS, params) + ") "
                + "AND (PKREGISTRO = :PK OR PKREGISTRO LIKE :PKLIKE ESCAPE '!')";
        return leitor.ler(jdbc, filtro, params);
    }
}
