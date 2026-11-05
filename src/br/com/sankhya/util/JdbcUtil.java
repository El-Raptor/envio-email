package br.com.sankhya.util;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.jape.sql.NativeSql;
import br.com.sankhya.modelcore.util.EntityFacadeFactory;

import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Centraliza abertura/fechamento de sessão JDBC e execução de NativeSql,
 * eliminando os blocos try/finally repetidos nas classes de acesso a dados.
 */
public final class JdbcUtil {

    private JdbcUtil() {
    }

    @FunctionalInterface
    public interface AcaoComSessao<T> {
        T executar(JdbcWrapper jdbc) throws Exception;
    }

    @FunctionalInterface
    public interface MapeadorLinha<T> {
        /** Retornar null descarta a linha. */
        T mapear(ResultSet rs) throws Exception;
    }

    /** Abre uma sessão JDBC, executa a ação e garante o fechamento. */
    public static <T> T comSessao(AcaoComSessao<T> acao) throws Exception {
        JdbcWrapper jdbc = null;
        try {
            jdbc = EntityFacadeFactory.getDWFFacade().getJdbcWrapper();
            jdbc.openSession();
            return acao.executar(jdbc);
        } finally {
            if (jdbc != null) JdbcWrapper.closeSession(jdbc);
        }
    }

    /** Executa um SELECT e mapeia cada linha. */
    public static <T> List<T> listar(JdbcWrapper jdbc, String sql, Map<String, Object> parametros,
                                     MapeadorLinha<T> mapeador) throws Exception {
        NativeSql nativeSql = null;
        ResultSet rs = null;
        try {
            nativeSql = new NativeSql(jdbc);
            nativeSql.appendSql(sql);
            for (Map.Entry<String, Object> p : parametros.entrySet())
                nativeSql.setNamedParameter(p.getKey(), p.getValue());

            rs = nativeSql.executeQuery();
            List<T> resultado = new ArrayList<>();
            while (rs.next()) {
                T item = mapeador.mapear(rs);
                if (item != null) resultado.add(item);
            }
            return resultado;
        } finally {
            if (rs != null) rs.close();
            NativeSql.releaseResources(nativeSql);
        }
    }

    /** Executa um comando (INSERT/UPDATE/DELETE). */
    public static void executar(JdbcWrapper jdbc, String sql, Map<String, Object> parametros) throws Exception {
        NativeSql nativeSql = null;
        try {
            nativeSql = new NativeSql(jdbc);
            nativeSql.appendSql(sql);
            for (Map.Entry<String, Object> p : parametros.entrySet())
                nativeSql.setNamedParameter(p.getKey(), p.getValue());
            nativeSql.executeUpdate();
        } finally {
            NativeSql.releaseResources(nativeSql);
        }
    }

    /** Executa um SELECT e retorna só a primeira linha mapeada (ou null). */
    public static <T> T primeiro(JdbcWrapper jdbc, String sql, Map<String, Object> parametros,
                                 MapeadorLinha<T> mapeador) throws Exception {
        List<T> lista = listar(jdbc, sql, parametros, mapeador);
        return lista.isEmpty() ? null : lista.get(0);
    }

    /** Monta o mapa de parâmetros: params("NUNOTA", 1, "TIPO", "N"). */
    public static Map<String, Object> params(Object... chaveValor) {
        if (chaveValor.length == 0) return Collections.emptyMap();
        Map<String, Object> mapa = new LinkedHashMap<>();
        for (int i = 0; i < chaveValor.length; i += 2)
            mapa.put((String) chaveValor[i], chaveValor[i + 1]);
        return mapa;
    }

    /** Gera ":P0, :P1, ..." e registra os valores em parametros, para cláusulas IN. */
    public static String clausulaIn(String prefixo, Object[] valores, Map<String, Object> parametros) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valores.length; i++) {
            sb.append(i == 0 ? "" : ", ").append(':').append(prefixo).append(i);
            parametros.put(prefixo + i, valores[i]);
        }
        return sb.toString();
    }
}
