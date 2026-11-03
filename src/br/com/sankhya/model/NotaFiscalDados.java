package br.com.sankhya.model;

import java.math.BigDecimal;

/**
 * Classe de modelo (DTO) responsável por agrupar e transitar as informações
 * principais de uma Nota Fiscal durante as rotinas de processamento e envio.
 *
 * <p><strong>Compatibilidade:</strong> Sankhya OM 4.35b128</p>
 *
 * @author Felipe Lopes (felipe.lopes@sankhya.com.br)
 * @since 05/08/2026
 */
public class NotaFiscalDados {
    private BigDecimal nuNota;
    private BigDecimal codUsu;
    private BigDecimal codParc;
    private BigDecimal codEmp;
    private BigDecimal nuRfe;
    private String emailParceiro;

    /**
     * Construtor da classe NotaFiscalDados.
     *
     * @param nuNota  Número único (Chave interna) da Nota Fiscal.
     * @param codUsu  Código do usuário associado à operação.
     * @param codParc Código do parceiro (Cliente/Fornecedor).
     * @param codEmp  Código da empresa emissora.
     */
    public NotaFiscalDados(BigDecimal nuNota, BigDecimal codUsu, BigDecimal codParc, BigDecimal codEmp) {
        this.nuNota = nuNota;
        this.codUsu = codUsu;
        this.codParc = codParc;
        this.codEmp = codEmp;
    }

    /**
     * @return O número único (NUNOTA) da nota.
     */
    public BigDecimal getNuNota() {
        return nuNota;
    }

    /**
     * @return O código numérico do usuário.
     */
    public BigDecimal getCodUsu() {
        return codUsu;
    }

    /**
     * @return O código numérico do parceiro.
     */
    public BigDecimal getCodParc() {
        return codParc;
    }

    /**
     * @return O código numérico da empresa.
     */
    public BigDecimal getCodEmp() {
        return codEmp;
    }

    /**
     * @return O número identificador do relatório (RFE).
     */
    public BigDecimal getNuRfe() {
        return nuRfe;
    }

    /**
     * @param nuRfe Define o número identificador do relatório.
     */
    public void setNuRfe(BigDecimal nuRfe) {
        this.nuRfe = nuRfe;
    }

    /**
     * @return O endereço de e-mail do parceiro associado à nota.
     */
    public String getEmailParceiro() {
        return emailParceiro;
    }

    /**
     * @param emailParceiro Define o endereço de e-mail do parceiro para envio.
     */
    public void setEmailParceiro(String emailParceiro) {
        this.emailParceiro = emailParceiro;
    }
}