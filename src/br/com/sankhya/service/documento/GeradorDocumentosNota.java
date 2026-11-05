package br.com.sankhya.service.documento;

import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.NotaFiscalDados;
import br.com.sankhya.service.NotaFiscalQueryService;
import br.com.sankhya.service.RelatorioService;
import br.com.sankhya.util.Log;
import com.sankhya.util.StringUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Gera os documentos da nota: PDF do relatório formatado (NURFE do modelo da TOP)
 * e XML da NF-e. Documento indisponível é omitido (com log), sem erro.
 */
public class GeradorDocumentosNota {

    private final NotaFiscalQueryService notaQueryService;
    private final RelatorioService relatorioService;

    public GeradorDocumentosNota() {
        this(new NotaFiscalQueryService(), new RelatorioService());
    }

    public GeradorDocumentosNota(NotaFiscalQueryService notaQueryService, RelatorioService relatorioService) {
        this.notaQueryService = notaQueryService;
        this.relatorioService = relatorioService;
    }

    public static String nomePdf(BigDecimal nuNota) {
        return "NF_" + nuNota.toPlainString() + ".pdf";
    }

    public static String nomeXml(BigDecimal nuNota) {
        return "nfe_" + nuNota.toPlainString() + ".xml";
    }

    /** Gera o PDF com o relatório do modelo de nota da TOP e o XML, se existir. */
    public List<ArquivoAnexo> gerar(NotaFiscalDados nota) throws Exception {
        List<ArquivoAnexo> documentos = new ArrayList<>();

        BigDecimal nuRfe = notaQueryService.buscarNumeroRelatorio(nota.getNuNota());
        if (nuRfe != null) {
            byte[] pdf = relatorioService.gerarPdfSankhya(nuRfe, nota.getNuNota(), nota.getCodUsu());
            if (pdf != null && pdf.length > 0)
                documentos.add(new ArquivoAnexo(nomePdf(nota.getNuNota()), "application/pdf", pdf));
        } else {
            Log.info(getClass(), "NUNOTA=" + nota.getNuNota() + ": TOP sem relatório formatado (NURFE); PDF não gerado.");
        }

        String xml = notaQueryService.buscarXml(nota.getNuNota());
        if (StringUtils.isNotEmpty(xml)) {
            documentos.add(new ArquivoAnexo(nomeXml(nota.getNuNota()), "text/xml",
                    xml.getBytes(StandardCharsets.UTF_8)));
        } else {
            Log.info(getClass(), "NUNOTA=" + nota.getNuNota() + ": nota sem XML na TGFNFE; XML não anexado.");
        }

        return documentos;
    }
}
