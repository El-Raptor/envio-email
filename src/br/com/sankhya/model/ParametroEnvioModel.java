package br.com.sankhya.model;

import java.math.BigDecimal;

/**
 * Parâmetro de envio de e-mail (AD_TCPPAR), vinculado ao envio por AD_TCPEDE.NUPAR.
 * Campos S/N são convertidos para boolean ('S' = true; vazio ou 'N' = false).
 */
public final class ParametroEnvioModel {

    private final BigDecimal nuPar;
    private final String descricao;
    private final BigDecimal codModelo;
    private final boolean enviarBoleto;
    private final boolean enviarNota;
    private final boolean anexoRegistroAmostra;
    private final boolean anexoNota;
    private final BigDecimal nuRfe;

    public ParametroEnvioModel(BigDecimal nuPar, String descricao, BigDecimal codModelo,
                               boolean enviarBoleto, boolean enviarNota,
                               boolean anexoRegistroAmostra, boolean anexoNota, BigDecimal nuRfe) {
        this.nuPar = nuPar;
        this.descricao = descricao;
        this.codModelo = codModelo;
        this.enviarBoleto = enviarBoleto;
        this.enviarNota = enviarNota;
        this.anexoRegistroAmostra = anexoRegistroAmostra;
        this.anexoNota = anexoNota;
        this.nuRfe = nuRfe;
    }

    /** NUPAR — nro. único do parâmetro. */
    public BigDecimal getNuPar() {
        return nuPar;
    }

    /** DESCRPAR — nome do parâmetro. */
    public String getDescricao() {
        return descricao;
    }

    /** CODMODELO — modelo de e-mail (TSIMEM); pode ser null. */
    public BigDecimal getCodModelo() {
        return codModelo;
    }

    /** BOLETO — se vai enviar o boleto. */
    public boolean isEnviarBoleto() {
        return enviarBoleto;
    }

    /** NOTA — se vai enviar a nota. */
    public boolean isEnviarNota() {
        return enviarNota;
    }

    /** ANEXO_REGAMOSTRA — se vai obter o anexo do registro de amostra. */
    public boolean isAnexoRegistroAmostra() {
        return anexoRegistroAmostra;
    }

    /** ANEXO_NOTA — se vai obter os anexos do portal de vendas. */
    public boolean isAnexoNota() {
        return anexoNota;
    }

    /** NURFE — relatório formatado adicional, gerado com o NUNOTA como parâmetro; pode ser null. */
    public BigDecimal getNuRfe() {
        return nuRfe;
    }
}
