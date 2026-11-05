package br.com.sankhya.service;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Interpreta templates de texto, substituindo variáveis no formato {@code &{NOME}}.
 *
 * <p><strong>Compatibilidade:</strong> Sankhya OM 4.35b128</p>
 *
 * @author Felipe Lopes (felipe.lopes@sankhya.com.br)
 * @since 05/08/2026
 */
public class TemplateParserService {

    private static final Pattern VARIAVEL = Pattern.compile("&\\{([A-Za-z0-9_]+)\\}");

    /**
     * Substitui cada {@code &{CHAVE}} pelo valor do dicionário.
     * Variáveis sem valor no dicionário permanecem no texto (veja {@link #variaveisNaoResolvidas}).
     * Valores null viram texto vazio.
     */
    public String processar(String template, Map<String, String> dicionarioVariaveis) {
        if (template == null || template.isEmpty() || dicionarioVariaveis == null || dicionarioVariaveis.isEmpty())
            return template;

        String textoProcessado = template;
        for (Map.Entry<String, String> variavel : dicionarioVariaveis.entrySet()) {
            String valor = variavel.getValue() != null ? variavel.getValue() : "";
            textoProcessado = textoProcessado.replace("&{" + variavel.getKey() + "}", valor);
        }
        return textoProcessado;
    }

    /** Nomes das variáveis {@code &{...}} que ainda restam no texto. */
    public Set<String> variaveisNaoResolvidas(String texto) {
        Set<String> nomes = new LinkedHashSet<>();
        if (texto == null) return nomes;
        Matcher m = VARIAVEL.matcher(texto);
        while (m.find()) nomes.add(m.group(1));
        return nomes;
    }
}
