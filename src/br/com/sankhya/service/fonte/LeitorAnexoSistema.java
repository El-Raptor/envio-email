package br.com.sankhya.service.fonte;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.repository.ParametroRepository;
import br.com.sankhya.util.ArquivoDisco;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;
import br.com.sankhya.util.MimeTypes;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Lê anexos do AnexoSistema ("clipe" / TSIANX). O arquivo fica sempre em disco:
 * {FREPBASEFOLDER}/Sistema/Anexos/{NOMEINSTANCIA}/{CHAVEARQUIVO}.
 *
 * Quem chama informa só o filtro (instância e PKREGISTRO); a leitura do arquivo
 * físico é a mesma para nota, item, laudo etc.
 */
public class LeitorAnexoSistema {

    private final ParametroRepository parametros;

    public LeitorAnexoSistema(ParametroRepository parametros) {
        this.parametros = parametros;
    }

    /**
     * @param filtroWhere Condição SQL sobre a TSIANX (sem "WHERE"), com parâmetros nomeados.
     * @param params      Valores dos parâmetros usados no filtro.
     */
    public List<ArquivoAnexo> ler(JdbcWrapper jdbc, String filtroWhere, Map<String, Object> params) throws Exception {
        String frepBase = parametros.buscarTexto(jdbc, "FREPBASEFOLDER");
        if (frepBase == null || frepBase.trim().isEmpty()) {
            Log.info(getClass(), "FREPBASEFOLDER vazio; anexos da TSIANX ignorados.");
            return Collections.emptyList();
        }
        File pastaAnexos = new File(new File(frepBase.trim(), "Sistema"), "Anexos");

        String sql = "SELECT NOMEINSTANCIA, PKREGISTRO, CHAVEARQUIVO, NOMEARQUIVO FROM TSIANX WHERE " + filtroWhere;

        return JdbcUtil.listar(jdbc, sql, params, rs -> {
            File fisico = new File(new File(pastaAnexos, rs.getString("NOMEINSTANCIA")), rs.getString("CHAVEARQUIVO"));
            byte[] bytes = ArquivoDisco.ler(fisico);
            if (bytes == null) return null;

            String nome = rs.getString("NOMEARQUIVO");
            if (nome == null || nome.trim().isEmpty()) nome = fisico.getName();
            Log.info(LeitorAnexoSistema.class, "Encontrado: " + rs.getString("PKREGISTRO") + " | " + nome
                    + " (" + bytes.length + " bytes)");
            return new ArquivoAnexo(nome.trim(), MimeTypes.porNome(nome), bytes);
        });
    }
}
