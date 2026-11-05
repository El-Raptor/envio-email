package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.util.JdbcUtil;

/**
 * Leitura de parâmetros do sistema (TSIPAR) via SQL.
 * Evita o MGECoreParameter, que exige jars extras no classpath de compilação.
 */
public class ParametroRepository {

    /** Valor global (CODUSU = 0) de um parâmetro do tipo texto, ou null. */
    public String buscarTexto(JdbcWrapper jdbc, String chave) throws Exception {
        return JdbcUtil.primeiro(jdbc,
                "SELECT TEXTO FROM TSIPAR WHERE CHAVE = :CHAVE AND CODUSU = 0",
                JdbcUtil.params("CHAVE", chave),
                rs -> rs.getString("TEXTO"));
    }
}
