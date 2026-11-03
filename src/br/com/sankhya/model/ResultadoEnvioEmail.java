package br.com.sankhya.model;

/** Resultado de um envio processado: quantos anexos foram enviados e quantos vieram da nota. */
public final class ResultadoEnvioEmail {

    private final int anexosEnviados;
    private final int anexosCopiadosDaNota;

    public ResultadoEnvioEmail(int anexosEnviados, int anexosCopiadosDaNota) {
        this.anexosEnviados = anexosEnviados;
        this.anexosCopiadosDaNota = anexosCopiadosDaNota;
    }

    public int getAnexosEnviados() {
        return anexosEnviados;
    }

    public int getAnexosCopiadosDaNota() {
        return anexosCopiadosDaNota;
    }

    /** Ex.: "Anexos: 3 (2 copiado(s) da nota)". */
    public String resumo() {
        return "Anexos: " + anexosEnviados
                + (anexosCopiadosDaNota > 0 ? " (" + anexosCopiadosDaNota + " copiado(s) da nota)" : "");
    }
}