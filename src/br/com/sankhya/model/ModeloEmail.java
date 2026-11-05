package br.com.sankhya.model;

import java.math.BigDecimal;

/**
 * Classe de modelo responsável por armazenar as informações de configuração e conteúdo
 * de um template de e-mail.
 *
 * <p>Esta classe agrupa os dados necessários para a composição da mensagem,
 * incluindo assunto, corpo do e-mail, código da configuração SMTP e remetente.</p>
 * <p><strong>Compatibilidade:</strong> Sankhya OM 4.35b128</p>
 *
 * @author Felipe Lopes (felipe.lopes@sankhya.com.br)
 * @since 05/08/2026
 */
public class ModeloEmail {
    private String assunto;
    private String conteudo;
    private BigDecimal codSmtp;
    private BigDecimal codUsuRemet;

    /**
     * @param assunto     Assunto principal do e-mail.
     * @param conteudo    Corpo de texto ou HTML do e-mail.
     * @param codSmtp     Código de configuração do servidor SMTP.
     * @param codUsuRemet Código numérico do usuário remetente.
     */
    public ModeloEmail(String assunto, String conteudo, BigDecimal codSmtp, BigDecimal codUsuRemet) {
        this.assunto = assunto;
        this.conteudo = conteudo;
        this.codSmtp = codSmtp;
        this.codUsuRemet = codUsuRemet;
    }

    /** Cópia com novo assunto e conteúdo (mantém SMTP e remetente). */
    public ModeloEmail comTextos(String novoAssunto, String novoConteudo) {
        return new ModeloEmail(novoAssunto, novoConteudo, codSmtp, codUsuRemet);
    }

    /** Cópia com outra conta SMTP (mantém textos e remetente). */
    public ModeloEmail comContaSmtp(BigDecimal novoCodSmtp) {
        return new ModeloEmail(assunto, conteudo, novoCodSmtp, codUsuRemet);
    }

    public String getAssunto() {
        return assunto;
    }

    /** Mantido por compatibilidade com o outro projeto (EnvioEmail). Prefira {@link #comTextos}. */
    public void setAssunto(String assunto) {
        this.assunto = assunto;
    }

    public String getConteudo() {
        return conteudo;
    }

    /** Mantido por compatibilidade com o outro projeto (EnvioEmail). Prefira {@link #comTextos}. */
    public void setConteudo(String conteudo) {
        this.conteudo = conteudo;
    }

    public BigDecimal getCodSmtp() {
        return codSmtp;
    }

    public BigDecimal getCodUsuRemet() {
        return codUsuRemet;
    }
}
