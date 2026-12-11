package br.com.sankhya.service.documento;

import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.modelcore.comercial.BoletoHelper;
import br.com.sankhya.repository.FinanceiroRepository;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;

import java.math.BigDecimal;
import java.util.List;

/**
 * Gera o PDF dos boletos de uma nota usando o motor de boletos do próprio Sankhya
 * ({@link BoletoHelper}), da mesma forma que a "Visualização de boleto em PDF" do Portal de Vendas:
 * reimpressão dos boletos já gerados, sem gerar novo nosso número nem registrar no banco.
 *
 * Usa a conta bancária e o modelo de boleto de cada título (TGFFIN.CODCTABCOINT / TSICTA).
 */
public class GeradorBoletoNota {

    /** Saída em arquivo PDF (BoletoHelper.SAIDA_BOLETO_VISUALIZACAO_PDF). */
    private static final int SAIDA_PDF = 1;
    /** Um boleto por título (agrupamento por NUFIN). */
    private static final int AGRUPAMENTO_POR_NUFIN = 1;

    private final FinanceiroRepository financeiroRepository;

    public GeradorBoletoNota() {
        this(new FinanceiroRepository());
    }

    public GeradorBoletoNota(FinanceiroRepository financeiroRepository) {
        this.financeiroRepository = financeiroRepository;
    }

    public static String nomeArquivo(BigDecimal nuNota) {
        return "Boleto_" + nuNota.toPlainString() + ".pdf";
    }

    /**
     * @return PDF com todos os boletos em aberto da nota (um arquivo, várias páginas),
     *         ou null se a nota não tiver título com boleto gerado (ex.: venda à vista, PIX, cartão).
     * @throws Exception se o Sankhya não conseguir gerar o PDF dos boletos existentes.
     */
    public ArquivoAnexo gerar(BigDecimal nuNota) throws Exception {
        List<BigDecimal> titulos = JdbcUtil.comSessao(jdbc -> financeiroRepository.listarTitulosComBoleto(jdbc, nuNota));
        if (titulos.isEmpty()) {
            Log.info(getClass(), "NUNOTA=" + nuNota + ": nenhum título a receber em aberto com boleto gerado "
                    + "(nosso número, código de barras e linha digitável); boleto não anexado.");
            return null;
        }

        Log.info(getClass(), "NUNOTA=" + nuNota + ": gerando PDF dos boletos dos títulos " + titulos);

        BoletoHelper.ConfiguracaoBoleto cfg = new BoletoHelper.ConfiguracaoBoleto();
        cfg.setFinanceirosSelecionados(titulos);
        cfg.setTipoSaidaBoleto(SAIDA_PDF);
        cfg.setAgrupamentoBoleto(AGRUPAMENTO_POR_NUFIN);
        cfg.setReimprimirBoleta(true);        // reimpressão: usa o nosso número já gerado
        cfg.setGerarNumeroBoleto(false);      // não gera nosso número novo
        cfg.setVisualizaPDFBoleto(true);
        cfg.setUsaContaBcoFinanceiros(true);  // conta/modelo de boleto de cada título

        BoletoHelper boletoHelper = new BoletoHelper();
        // validarGeracao = true; carregarFilaImpressao = false (não usa fila de impressão,
        // que é para impressora e controla numeração de remessa)
        boletoHelper.gerarBoleto(cfg, true, false);

        byte[] pdf = boletoHelper.getBoletosPDF();
        if (pdf == null || pdf.length == 0)
            throw new Exception("O Sankhya não gerou o PDF dos boletos da nota " + nuNota
                    + " (conta com boleto via API/registro online não gera PDF por esta rotina).");

        return new ArquivoAnexo(nomeArquivo(nuNota), "application/pdf", pdf);
    }
}
