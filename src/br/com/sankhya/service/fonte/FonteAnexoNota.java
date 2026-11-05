package br.com.sankhya.service.fonte;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.ParametroEnvioService;

import java.math.BigDecimal;
import java.util.List;

/**
 * Origem de anexos de uma nota. Para incluir uma nova origem, basta criar outra
 * implementação e registrá-la no {@link br.com.sankhya.service.AnexoNotaService}.
 */
public interface FonteAnexoNota {

    /** Se esta fonte deve ser usada para o parâmetro do envio (AD_TCPPAR). */
    boolean habilitada(ParametroEnvioService parametro);

    /** Lista os anexos da nota já carregados em memória. Nota sem anexos → lista vazia. */
    List<ArquivoAnexo> buscar(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception;
}
