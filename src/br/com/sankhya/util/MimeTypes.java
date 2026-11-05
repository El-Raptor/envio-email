package br.com.sankhya.util;

import java.net.URLConnection;

/** Resolução de MIME type de anexos. */
public final class MimeTypes {

    public static final String PADRAO = "application/octet-stream";

    private MimeTypes() {
    }

    /** Pela extensão do nome do arquivo. */
    public static String porNome(String nomeArquivo) {
        String mime = nomeArquivo != null ? URLConnection.guessContentTypeFromName(nomeArquivo) : null;
        return mime != null ? mime : PADRAO;
    }

    /**
     * Pela extensão e, se não der, pelo TSIATA.TIPOCONTEUDO
     * (P = pdf, I = imagem, X = excel). A extensão vem primeiro por ser mais precisa.
     */
    public static String porTipoConteudoTsiata(String tipoConteudo, String nomeArquivo) {
        String porNome = porNome(nomeArquivo);
        if (!PADRAO.equals(porNome)) return porNome;
        if ("P".equals(tipoConteudo)) return "application/pdf";
        if ("I".equals(tipoConteudo)) return "image/jpeg";
        if ("X".equals(tipoConteudo)) return "application/vnd.ms-excel";
        return PADRAO;
    }

    /** MIME → TSIATA.TIPOCONTEUDO (P = pdf, I = imagem, X = excel, O = outro). */
    public static String tipoConteudoTsiata(String mimeType) {
        if ("application/pdf".equals(mimeType)) return "P";
        if (mimeType != null && mimeType.startsWith("image/")) return "I";
        if (mimeType != null && (mimeType.contains("excel") || mimeType.contains("spreadsheet"))) return "X";
        return "O";
    }
}
