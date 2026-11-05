package br.com.sankhya.model;

/**
 * Arquivo de anexo já carregado em memória (sem cabeçalho de metadados).
 * Objeto imutável usado para transportar anexos entre fontes, serviço e repositório.
 */
public final class ArquivoAnexo {

    private final String nome;
    private final String mimeType;
    private final byte[] bytes;

    public ArquivoAnexo(String nome, String mimeType, byte[] bytes) {
        this.nome = nome;
        this.mimeType = mimeType;
        this.bytes = bytes;
    }

    public String getNome() {
        return nome;
    }

    public String getMimeType() {
        return mimeType;
    }

    public byte[] getBytes() {
        return bytes;
    }
}
