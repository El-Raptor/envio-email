package br.com.sankhya.util;

import br.com.sankhya.model.ArquivoAnexo;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Monta o conteúdo no formato de campo-arquivo do Sankhya:
 * {@code __start_fileinformation__{"name":..,"size":..,"type":..}__end_fileinformation__} + bytes.
 *
 * É o inverso do {@link br.com.sankhya.service.BlobService#extrairBytesLimpos}.
 */
public final class FormatadorCampoArquivo {

    private static final String TAG_INICIO = "__start_fileinformation__";
    private static final String TAG_FIM = "__end_fileinformation__";

    private FormatadorCampoArquivo() {
    }

    public static byte[] comCabecalho(ArquivoAnexo arquivo) throws Exception {
        String nomeSeguro = arquivo.getNome().replace("\"", "'");
        String cabecalho = TAG_INICIO
                + "{\"name\":\"" + nomeSeguro + "\","
                + "\"size\":" + arquivo.getBytes().length + ","
                + "\"type\":\"" + arquivo.getMimeType() + "\"}"
                + TAG_FIM;

        ByteArrayOutputStream out = new ByteArrayOutputStream(cabecalho.length() + arquivo.getBytes().length);
        out.write(cabecalho.getBytes(StandardCharsets.UTF_8));
        out.write(arquivo.getBytes());
        return out.toByteArray();
    }
}
