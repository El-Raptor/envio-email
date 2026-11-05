package br.com.sankhya.service.fonte;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.ParametroEnvioService;
import br.com.sankhya.repository.ParametroRepository;
import br.com.sankhya.util.ArquivoDisco;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;
import br.com.sankhya.util.MimeTypes;

import java.io.File;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Anexos da nota na TSIATA (TIPO N = nota, I = itens).
 * Conteúdo no BLOB (GUARDAANEXOBD = Banco) ou em disco (GUARDAANEXOBD = Diretório).
 */
public class TsiataFonteAnexo implements FonteAnexoNota {

    private static final String[] TIPOS = {"N", "I"};

    private final ParametroRepository parametros;
    private final LocalizadorArquivoTsiata localizador;

    public TsiataFonteAnexo(ParametroRepository parametros, LocalizadorArquivoTsiata localizador) {
        this.parametros = parametros;
        this.localizador = localizador;
    }

    /** Habilitada por AD_TCPPAR.ANEXO_NOTA = 'S'. */
    @Override
    public boolean habilitada(ParametroEnvioService parametro) {
        return parametro != null && parametro.isAnexoNota();
    }

    @Override
    public List<ArquivoAnexo> buscar(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        // Lido antes da consulta principal: evita duas consultas abertas na mesma conexão
        String frepBase = parametros.buscarTexto(jdbc, "FREPBASEFOLDER");

        Map<String, Object> params = new LinkedHashMap<>();
        params.put("NUNOTA", nuNota);
        String sql = "SELECT TIPO, DESCRICAO, ARQUIVO, IDENTIFICACAOARQUIVO, TIPOCONTEUDO, "
                + "       DTINCLUSAO, DTALTER, CONTEUDO "
                + "  FROM TSIATA "
                + " WHERE CODATA = :NUNOTA AND TIPO IN (" + JdbcUtil.clausulaIn("TIPO", TIPOS, params) + ")";

        return JdbcUtil.listar(jdbc, sql, params, rs -> {
            String arquivo = rs.getString("ARQUIVO");
            String descricao = rs.getString("DESCRICAO");
            Blob conteudo = rs.getBlob("CONTEUDO");

            byte[] bytes;
            if (conteudo != null && conteudo.length() > 0) {
                bytes = conteudo.getBytes(1, (int) conteudo.length());
            } else {
                Timestamp data = rs.getTimestamp("DTINCLUSAO") != null
                        ? rs.getTimestamp("DTINCLUSAO") : rs.getTimestamp("DTALTER");
                bytes = ArquivoDisco.ler(
                        localizador.localizar(rs.getString("IDENTIFICACAOARQUIVO"), arquivo, data, frepBase));
            }
            if (bytes == null) return null;

            // ARQUIVO tem o nome com extensão; DESCRICAO pode ser só um rótulo ("138", "CNH")
            String nome = nomeArquivo(arquivo, descricao);
            Log.info(TsiataFonteAnexo.class, "Encontrado: TIPO=" + rs.getString("TIPO") + " | " + nome
                    + " (" + bytes.length + " bytes)");
            return new ArquivoAnexo(nome, MimeTypes.porTipoConteudoTsiata(rs.getString("TIPOCONTEUDO"), nome), bytes);
        });
    }

    private String nomeArquivo(String arquivo, String descricao) {
        if (arquivo != null && !arquivo.trim().isEmpty()) return new File(arquivo.trim()).getName();
        if (descricao != null && !descricao.trim().isEmpty()) return descricao.trim();
        return "anexo";
    }
}
