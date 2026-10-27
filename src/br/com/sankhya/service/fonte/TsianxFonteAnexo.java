package br.com.sankhya.service.fonte;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.repository.ParametroRepository;
import br.com.sankhya.util.ArquivoDisco;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;
import br.com.sankhya.util.MimeTypes;

import java.io.File;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Anexos do "clipe" (AnexoSistema / TSIANX) da nota e dos itens.
 * Arquivo sempre em disco: {FREPBASEFOLDER}/Sistema/Anexos/{NOMEINSTANCIA}/{CHAVEARQUIVO}.
 */
public class TsianxFonteAnexo implements FonteAnexoNota {

    private static final String[] INSTANCIAS = {"ItemNota", "CabecalhoNota"};

    private final ParametroRepository parametros;

    public TsianxFonteAnexo(ParametroRepository parametros) {
        this.parametros = parametros;
    }

    @Override
    public List<ArquivoAnexo> buscar(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        String frepBase = parametros.buscarTexto(jdbc, "FREPBASEFOLDER");
        if (frepBase == null || frepBase.trim().isEmpty()) {
            Log.info(getClass(), "FREPBASEFOLDER vazio; anexos da TSIANX ignorados.");
            return Collections.emptyList();
        }
        File pastaAnexos = new File(new File(frepBase.trim(), "Sistema"), "Anexos");

        Map<String, Object> params = new LinkedHashMap<>();
        String pk = nuNota.toPlainString();
        params.put("PK", pk);
        params.put("PKLIKE", pk + "!_%"); // CabecalhoNota = "NUNOTA"; ItemNota = "NUNOTA_SEQUENCIA"
        String sql = "SELECT NOMEINSTANCIA, CHAVEARQUIVO, NOMEARQUIVO "
                + "  FROM TSIANX "
                + " WHERE NOMEINSTANCIA IN (" + JdbcUtil.clausulaIn("INST", INSTANCIAS, params) + ") "
                + "   AND (PKREGISTRO = :PK OR PKREGISTRO LIKE :PKLIKE ESCAPE '!')";

        return JdbcUtil.listar(jdbc, sql, params, rs -> {
            File fisico = new File(new File(pastaAnexos, rs.getString("NOMEINSTANCIA")), rs.getString("CHAVEARQUIVO"));
            byte[] bytes = ArquivoDisco.ler(fisico);
            if (bytes == null) return null;

            String nome = rs.getString("NOMEARQUIVO");
            if (nome == null || nome.trim().isEmpty()) nome = fisico.getName();
            Log.info(TsianxFonteAnexo.class, "Encontrado: " + nome + " (" + bytes.length + " bytes)");
            return new ArquivoAnexo(nome.trim(), MimeTypes.porNome(nome), bytes);
        });
    }
}