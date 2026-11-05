package br.com.sankhya.util;

import java.security.MessageDigest;

/** Hash de conteúdo para detectar anexos repetidos independentemente do nome. */
public final class HashUtil {

    private HashUtil() {
    }

    public static String sha256(byte[] conteudo) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(conteudo);
        StringBuilder sb = new StringBuilder(hash.length * 2);
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
