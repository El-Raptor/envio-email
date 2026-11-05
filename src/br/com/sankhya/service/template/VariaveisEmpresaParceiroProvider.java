package br.com.sankhya.service.template;

import br.com.sankhya.model.NotaFiscalDados;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.NotaRepository;
import br.com.sankhya.service.VariaveisTemplateQueryService;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;

import java.util.Collections;
import java.util.Map;

/**
 * Variáveis de empresa e parceiro, a partir da nota vinculada ao envio (AD_TCPEDE.NUNOTA → TGFCAB).
 * Envio sem nota → sem variáveis.
 */
public class VariaveisEmpresaParceiroProvider implements ProvedorVariaveisTemplate {

    private final NotaRepository notaRepository;
    private final VariaveisTemplateQueryService variaveisQueryService;

    public VariaveisEmpresaParceiroProvider() {
        this(new NotaRepository(), new VariaveisTemplateQueryService());
    }

    public VariaveisEmpresaParceiroProvider(NotaRepository notaRepository,
                                            VariaveisTemplateQueryService variaveisQueryService) {
        this.notaRepository = notaRepository;
        this.variaveisQueryService = variaveisQueryService;
    }

    @Override
    public Map<String, String> carregar(SolicitacaoEnvioEmail solicitacao) throws Exception {
        if (solicitacao.getNuNota() == null)
            return Collections.emptyMap();

        NotaFiscalDados nota = JdbcUtil.comSessao(jdbc -> notaRepository.buscarDados(jdbc, solicitacao.getNuNota()));
        if (nota == null) {
            Log.info(getClass(), "Nota " + solicitacao.getNuNota() + " não encontrada; variáveis não carregadas.");
            return Collections.emptyMap();
        }
        return variaveisQueryService.carregarVariaveis(nota.getCodEmp(), nota.getCodParc());
    }
}
