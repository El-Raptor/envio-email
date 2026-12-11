package br.com.sankhya.service.documento;

import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.NotaFiscalDados;
import br.com.sankhya.model.ParametroEnvioModel;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.NotaRepository;
import br.com.sankhya.repository.RelatorioRepository;
import br.com.sankhya.service.RelatorioService;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;
import com.sankhya.util.ExceptionNavigator;

import java.math.BigDecimal;
import java.util.Collections;

/**
 * Relatório formatado adicional do parâmetro (AD_TCPPAR.NURFE), gerado com o NUNOTA do
 * envio no parâmetro PK_NUNOTA do relatório e anexado ao envio (AUTOMATICO = 'S').
 * Independe do flag NOTA.
 *
 * Nome do arquivo: "{TSIRFE.PREFIXOANEXO ou DESCRICAO}_{NUNOTA}.pdf"
 * (sem nenhum dos dois: "Relatorio_{NURFE}_{NUNOTA}.pdf"). Mesmo nome já anexado é substituído.
 */
public class RelatorioAdicionalEnvioService {

    private final NotaRepository notaRepository;
    private final RelatorioRepository relatorioRepository;
    private final RelatorioService relatorioService;
    private final AnexadorDocumentosNota anexador;

    public RelatorioAdicionalEnvioService() {
        this(new NotaRepository(), new RelatorioRepository(), new RelatorioService(), new AnexadorDocumentosNota());
    }

    public RelatorioAdicionalEnvioService(NotaRepository notaRepository, RelatorioRepository relatorioRepository,
                                          RelatorioService relatorioService, AnexadorDocumentosNota anexador) {
        this.notaRepository = notaRepository;
        this.relatorioRepository = relatorioRepository;
        this.relatorioService = relatorioService;
        this.anexador = anexador;
    }

    /** @return 1 se gerou e anexou; 0 se o parâmetro não tem NURFE ou o envio não tem nota. */
    public int anexarSeConfigurado(SolicitacaoEnvioEmail solicitacao, ParametroEnvioModel parametro) throws Exception {
        if (parametro == null || parametro.getNuRfe() == null)
            return 0;
        if (solicitacao.getNuNota() == null) {
            Log.info(getClass(), "NUENVIO=" + solicitacao.getNuEnvio() + ": parâmetro com NURFE "
                    + parametro.getNuRfe() + ", mas o envio não tem NUNOTA; relatório não gerado.");
            return 0;
        }

        BigDecimal nuRfe = parametro.getNuRfe();
        BigDecimal nuNota = solicitacao.getNuNota();

        NotaFiscalDados nota = JdbcUtil.comSessao(jdbc -> notaRepository.buscarDados(jdbc, nuNota));
        if (nota == null)
            throw new Exception("Nota " + nuNota + " vinculada ao envio não foi encontrada.");

        // Relatório adicional recebe a nota no parâmetro PK_NUNOTA (a NF-e usa NUNOTA)
        byte[] pdf;
        try {
            pdf = relatorioService.gerarPdfSankhya(nuRfe, RelatorioService.PARAM_PK_NUNOTA, nuNota, nota.getCodUsu());
        } catch (Exception e) {
            throw new Exception("[Relatório " + nuRfe + "] " + ExceptionNavigator.getLastNotEmptyMessage(e), e);
        }
        if (pdf == null || pdf.length == 0)
            throw new Exception("[Relatório " + nuRfe + "] O relatório não gerou conteúdo para a nota " + nuNota + ".");

        String nomeBase = JdbcUtil.comSessao(jdbc -> relatorioRepository.buscarNomeAnexo(jdbc, nuRfe));
        String nome = nomeArquivo(nomeBase, nuRfe, nuNota);

        anexador.anexarNoEnvio(solicitacao.getNuEnvio(),
                Collections.singletonList(new ArquivoAnexo(nome, "application/pdf", pdf)));
        Log.info(getClass(), "NUENVIO=" + solicitacao.getNuEnvio() + ": relatório " + nuRfe + " anexado como " + nome);
        return 1;
    }

    private static String nomeArquivo(String nomeBase, BigDecimal nuRfe, BigDecimal nuNota) {
        String base = nomeBase != null ? nomeBase : "Relatorio_" + nuRfe.toPlainString();
        // Remove caracteres inválidos em nome de arquivo (Windows/Linux) e aspas do cabeçalho
        base = base.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return base + "_" + nuNota.toPlainString() + ".pdf";
    }
}
