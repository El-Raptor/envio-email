package br.com.sankhya.service.template;

import br.com.sankhya.model.SolicitacaoEnvioEmail;

import java.util.Map;

/**
 * Fornece variáveis {@code &{NOME}} para interpretar o modelo de e-mail.
 * Novas fontes de variáveis (ex.: dados da nota, do financeiro) entram como novas implementações.
 */
public interface ProvedorVariaveisTemplate {

    /** Variáveis disponíveis para o envio. Sem dados → mapa vazio (nunca null). */
    Map<String, String> carregar(SolicitacaoEnvioEmail solicitacao) throws Exception;
}
