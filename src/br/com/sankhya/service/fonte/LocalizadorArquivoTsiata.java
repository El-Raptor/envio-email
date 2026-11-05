package br.com.sankhya.service.fonte;

import br.com.sankhya.util.Log;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Localiza o arquivo físico de um anexo da TSIATA gravado em diretório
 * ({pasta do usuário}/SankhyaW/Anexos, com subpastas ano/mês/dia).
 *
 * Ordem: caminho absoluto → pasta base → subpasta da data → busca pelo nome (mais recente).
 */
public class LocalizadorArquivoTsiata {

    private static final int PROFUNDIDADE_BUSCA = 4;

    public File localizar(String identificacao, String arquivo, Timestamp data, String frepBase) {
        List<String> nomes = new ArrayList<>();
        if (identificacao != null && !identificacao.trim().isEmpty()) nomes.add(identificacao.trim());
        if (arquivo != null && !arquivo.trim().isEmpty()) nomes.add(arquivo.trim());
        if (nomes.isEmpty()) return null;

        for (String nome : nomes) {
            File f = new File(nome);
            if (f.isAbsolute() && f.isFile()) return f;
        }

        List<File> bases = pastasBase(frepBase);
        List<String> subpastas = subpastasDaData(data);

        for (File base : bases) {
            if (!base.isDirectory()) continue;

            for (String nome : nomes) {
                String simples = new File(nome).getName();
                File f = new File(base, simples);
                if (f.isFile()) return f;
                for (String sub : subpastas) {
                    f = new File(new File(base, sub), simples);
                    if (f.isFile()) return f;
                }
            }

            File achado = buscarPorNome(base, nomes);
            if (achado != null) return achado;
        }

        Log.info(getClass(), "Arquivo não localizado: ARQUIVO=" + arquivo
                + " | IDENTIFICACAOARQUIVO=" + identificacao + " | bases=" + bases);
        return null;
    }

    private List<File> pastasBase(String frepBase) {
        List<File> bases = new ArrayList<>();
        bases.add(new File(new File(System.getProperty("user.home"), "SankhyaW"), "Anexos"));
        if (frepBase != null && !frepBase.trim().isEmpty())
            bases.add(new File(new File(frepBase.trim(), "SankhyaW"), "Anexos"));
        return bases;
    }

    private List<String> subpastasDaData(Timestamp data) {
        List<String> subpastas = new ArrayList<>();
        if (data != null) {
            String sep = File.separator;
            subpastas.add(new SimpleDateFormat("yyyy" + sep + "MM" + sep + "dd").format(data));
            subpastas.add(new SimpleDateFormat("yyyy" + sep + "M" + sep + "d").format(data));
        }
        return subpastas;
    }

    private File buscarPorNome(File base, List<String> nomes) {
        Set<String> alvos = new HashSet<>();
        for (String n : nomes) alvos.add(new File(n).getName());

        try (Stream<Path> caminhos = Files.walk(base.toPath(), PROFUNDIDADE_BUSCA)) {
            return caminhos.filter(Files::isRegularFile)
                    .filter(p -> alvos.contains(p.getFileName().toString()))
                    .map(Path::toFile)
                    .max((a, b) -> Long.compare(a.lastModified(), b.lastModified()))
                    .orElse(null);
        } catch (Exception e) {
            Log.info(getClass(), "Falha na busca em " + base.getPath() + ": " + e.getMessage());
            return null;
        }
    }
}
