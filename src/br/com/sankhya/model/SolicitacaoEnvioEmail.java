package br.com.sankhya.model;

import java.math.BigDecimal;

/**
 * Dados de um envio de e-mail (registro da AD_TCPEDE), desacoplados da tela.
 *
 * Permite que os serviços sejam usados pelo botão de ação, por eventos ou jobs
 * sem depender de {@code Registro}/{@code ContextoAcao}.
 */
public final class SolicitacaoEnvioEmail {

    private final BigDecimal nuEnvio;
    private final BigDecimal nuNota;
    private final BigDecimal codModelo;
    private final String assunto;
    private final String corpo;
    private final String destinatarios;

    public SolicitacaoEnvioEmail(BigDecimal nuEnvio, BigDecimal nuNota, BigDecimal codModelo,
                                 String assunto, String corpo, String destinatarios) {
        this.nuEnvio = nuEnvio;
        this.nuNota = nuNota;
        this.codModelo = codModelo;
        this.assunto = assunto;
        this.corpo = corpo;
        this.destinatarios = destinatarios;
    }

    public BigDecimal getNuEnvio() {
        return nuEnvio;
    }

    /** Nota vinculada (AD_TCPEDE.NUNOTA); pode ser null. */
    public BigDecimal getNuNota() {
        return nuNota;
    }

    /** Modelo da TSIMEM; null = usar assunto/corpo do próprio envio. */
    public BigDecimal getCodModelo() {
        return codModelo;
    }

    public String getAssunto() {
        return assunto;
    }

    public String getCorpo() {
        return corpo;
    }

    public String getDestinatarios() {
        return destinatarios;
    }
}