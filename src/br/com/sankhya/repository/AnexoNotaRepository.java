package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.jape.wrapper.JapeFactory;
import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.MimeTypes;
import com.sankhya.util.TimeUtils;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * Anexos da nota na TSIATA (os mesmos de "Visualizar/Anexar Documentos" da Central).
 *
 * O conteúdo é gravado no BLOB (CONTEUDO). Esse formato convive com o GUARDAANEXOBD
 * = Diretório: a própria base já tem anexos da TSIATA com BLOB e outros em disco.
 */
public class AnexoNotaRepository {

    /** Nome da instância da TSIATA no dicionário (TDDINS.NOMEINSTANCIA). */
    private static final String INSTANCIA = "Anexo";
    /** TSIATA.TIPO dos anexos da nota (cabeçalho). */
    private static final String TIPO_NOTA = "N";

    /** Remove o anexo da nota com essa descrição (usado para substituir um documento gerado). */
    public void excluirPorDescricao(JdbcWrapper jdbc, BigDecimal nuNota, String descricao) throws Exception {
        JdbcUtil.executar(jdbc,
                "DELETE FROM TSIATA WHERE CODATA = :NUNOTA AND TIPO = :TIPO AND DESCRICAO = :DESCRICAO",
                JdbcUtil.params("NUNOTA", nuNota, "TIPO", TIPO_NOTA, "DESCRICAO", descricao));
    }

    public void inserir(BigDecimal nuNota, BigDecimal codUsu, ArquivoAnexo arquivo) throws Exception {
        Timestamp agora = TimeUtils.getNow();
        JapeFactory.dao(INSTANCIA).create()
                .set("CODATA", nuNota)
                .set("TIPO", TIPO_NOTA)
                .set("SEQUENCIA", BigDecimal.ZERO)
                .set("DESCRICAO", arquivo.getNome())
                .set("ARQUIVO", arquivo.getNome())
                .set("TIPOCONTEUDO", MimeTypes.tipoConteudoTsiata(arquivo.getMimeType()))
                .set("CONTEUDO", arquivo.getBytes())
                .set("CODUSU", codUsu)
                .set("DTINCLUSAO", agora)
                .set("DTALTER", agora)
                .save();
    }
}
