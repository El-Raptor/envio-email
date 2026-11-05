package br.com.sankhya.model;

/** Resultado de um envio processado. */
public final class ResultadoEnvioEmail {

    private final int anexosEnviados;
    private final int anexosCopiadosDaNota;
    private final int documentosGerados;

    public ResultadoEnvioEmail(int anexosEnviados, int anexosCopiadosDaNota, int documentosGerados) {
        this.anexosEnviados = anexosEnviados;
        this.anexosCopiadosDaNota = anexosCopiadosDaNota;
        this.documentosGerados = documentosGerados;
    }

    public int getAnexosEnviados() {
        return anexosEnviados;
    }

    public int getAnexosCopiadosDaNota() {
        return anexosCopiadosDaNota;
    }

    public int getDocumentosGerados() {
        return documentosGerados;
    }

    /** Ex.: "Anexos: 5 (2 copiado(s) da nota, 3 documento(s) gerado(s))". */
    public String resumo() {
        StringBuilder detalhe = new StringBuilder();
        if (anexosCopiadosDaNota > 0) detalhe.append(anexosCopiadosDaNota).append(" copiado(s) da nota");
        if (documentosGerados > 0) {
            if (detalhe.length() > 0) detalhe.append(", ");
            detalhe.append(documentosGerados).append(" documento(s) gerado(s)");
        }
        return "Anexos: " + anexosEnviados + (detalhe.length() > 0 ? " (" + detalhe + ")" : "");
    }
}
