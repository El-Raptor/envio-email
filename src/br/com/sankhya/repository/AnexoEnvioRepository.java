package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.jape.wrapper.JapeFactory;
import br.com.sankhya.service.BlobService;
import br.com.sankhya.util.HashUtil;
import br.com.sankhya.util.AnalisadorDeBlob;
import br.com.sankhya.util.JdbcUtil;

import java.math.BigDecimal;
import java.sql.Blob;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Acesso à tabela de anexos do envio (AD_TCPANX: NUANEXO, NUENVIO, ANEXO, AUTOMATICO).
 *
 * AUTOMATICO = 'S' marca os anexos gravados pelo sistema (anexos da nota, termo de
 * conformidade, NF, relatório). Vazio ou 'N' = anexo colocado manualmente na tela.
 */
public class AnexoEnvioRepository {

    /** Nome da instância no dicionário (TDDINS.NOMEINSTANCIA). */
    private static final String INSTANCIA = "AD_TCPANX";

    private final BlobService blobService;
    private final AnalisadorDeBlob analisadorDeBlob;

    public AnexoEnvioRepository() {
        this(new BlobService(), new AnalisadorDeBlob());
    }

    public AnexoEnvioRepository(BlobService blobService, AnalisadorDeBlob analisadorDeBlob) {
        this.blobService = blobService;
        this.analisadorDeBlob = analisadorDeBlob;
    }

    /** Hash SHA-256 do conteúdo real (sem cabeçalho) de cada anexo já gravado no envio. */
    public Set<String> listarHashesDoEnvio(JdbcWrapper jdbc, BigDecimal nuEnvio) throws Exception {
        return new HashSet<>(JdbcUtil.listar(jdbc,
                "SELECT ANEXO FROM AD_TCPANX WHERE NUENVIO = :NUENVIO",
                JdbcUtil.params("NUENVIO", nuEnvio),
                rs -> {
                    Blob blob = rs.getBlob("ANEXO");
                    return blob != null ? HashUtil.sha256(blobService.extrairBytesLimpos(blob)) : null;
                }));
    }

    /**
     * Próximo NUANEXO, pelo MAX da tabela inteira: o número é único tanto se a PK
     * for só NUANEXO quanto se for composta (NUENVIO + NUANEXO).
     */
    public BigDecimal proximoNuAnexo(JdbcWrapper jdbc) throws Exception {
        BigDecimal ultimo = JdbcUtil.primeiro(jdbc,
                "SELECT MAX(NUANEXO) AS ULT FROM AD_TCPANX",
                JdbcUtil.params(),
                rs -> rs.getBigDecimal("ULT"));
        return (ultimo == null ? BigDecimal.ZERO : ultimo).add(BigDecimal.ONE);
    }

    /** Grava um anexo (conteúdo já com o cabeçalho de campo-arquivo). */
    /** Grava um anexo gerado pelo sistema (AUTOMATICO = 'S'); conteúdo já com o cabeçalho de campo-arquivo. */
    public void inserir(BigDecimal nuAnexo, BigDecimal nuEnvio, byte[] conteudo) throws Exception {
        JapeFactory.dao(INSTANCIA).create()
                .set("NUANEXO", nuAnexo)
                .set("NUENVIO", nuEnvio)
                .set("ANEXO", conteudo)
                .set("AUTOMATICO", "S")
                .save();
    }

    /** NUANEXO dos anexos do envio cujo nome (cabeçalho do BLOB) é igual ao informado. */
    public List<BigDecimal> buscarNuAnexosPorNome(JdbcWrapper jdbc, BigDecimal nuEnvio, String nomeArquivo)
            throws Exception {
        return JdbcUtil.listar(jdbc,
                "SELECT NUANEXO, ANEXO FROM AD_TCPANX WHERE NUENVIO = :NUENVIO",
                JdbcUtil.params("NUENVIO", nuEnvio),
                rs -> {
                    Blob blob = rs.getBlob("ANEXO");
                    if (blob == null) return null;
                    String nome = analisadorDeBlob.analisar(blob).getNome();
                    return nomeArquivo.equalsIgnoreCase(nome) ? rs.getBigDecimal("NUANEXO") : null;
                });
    }

    /**
     * Remove todos os anexos gravados pelo sistema no envio (AUTOMATICO = 'S').
     * Anexos manuais (AUTOMATICO vazio ou 'N') são mantidos.
     *
     * @return Quantidade de anexos automáticos que existiam antes da limpeza.
     */
    public int excluirAutomaticos(JdbcWrapper jdbc, BigDecimal nuEnvio) throws Exception {
        Integer qtd = JdbcUtil.primeiro(jdbc,
                "SELECT COUNT(1) AS QTD FROM AD_TCPANX WHERE NUENVIO = :NUENVIO AND AUTOMATICO = 'S'",
                JdbcUtil.params("NUENVIO", nuEnvio),
                rs -> rs.getInt("QTD"));
        if (qtd == null || qtd == 0)
            return 0;

        JdbcUtil.executar(jdbc,
                "DELETE FROM AD_TCPANX WHERE NUENVIO = :NUENVIO AND AUTOMATICO = 'S'",
                JdbcUtil.params("NUENVIO", nuEnvio));
        return qtd;
    }

    public void excluir(JdbcWrapper jdbc, BigDecimal nuEnvio, BigDecimal nuAnexo) throws Exception {
        JdbcUtil.executar(jdbc,
                "DELETE FROM AD_TCPANX WHERE NUENVIO = :NUENVIO AND NUANEXO = :NUANEXO",
                JdbcUtil.params("NUENVIO", nuEnvio, "NUANEXO", nuAnexo));
    }
}
