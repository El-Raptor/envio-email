package br.com.sankhya.util;

import java.io.File;
import java.nio.file.Files;

/** Leitura tolerante de arquivos físicos: falha vira log + null, sem derrubar o processo. */
public final class ArquivoDisco {

    private ArquivoDisco() {
    }

    public static byte[] ler(File arquivo) {
        if (arquivo == null) return null;
        if (!arquivo.isFile()) {
            Log.info(ArquivoDisco.class, "Arquivo físico não encontrado: " + arquivo.getPath());
            return null;
        }
        try {
            return Files.readAllBytes(arquivo.toPath());
        } catch (Exception e) {
            Log.info(ArquivoDisco.class, "Falha ao ler " + arquivo.getPath() + ": " + e.getMessage());
            return null;
        }
    }
}
