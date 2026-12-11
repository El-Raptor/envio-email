package br.com.sankhya.service.documento;

import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.NotaFiscalDados;
import br.com.sankhya.model.ParametroEnvioModel;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.NotaRepository;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;
import com.sankhya.util.ExceptionNavigator;

import java.util.List;

/**
 * Gera a nota fiscal (PDF do relatório formatado + XML, se existir) e anexa ao envio,
 * quando AD_TCPPAR.NOTA = 'S'. O PDF usa o relatório do modelo de nota da TOP.
 * Documentos de mesmo nome já anexados ao envio são substituídos.
 */
public class DocumentosNotaEnvioService {

    private final NotaRepository notaRepository;
    private final GeradorDocumentosNota gerador;
    private final AnexadorDocumentosNota anexador;

    public DocumentosNotaEnvioService() {
        this(new NotaRepository(), new GeradorDocumentosNota(), new AnexadorDocumentosNota());
    }

    public DocumentosNotaEnvioService(NotaRepository notaRepository, GeradorDocumentosNota gerador,
                                      AnexadorDocumentosNota anexador) {
        this.notaRepository = notaRepository;
        this.gerador = gerador;
        this.anexador = anexador;
    }

    /** @return Quantidade de documentos anexados (0 se desabilitado ou sem nota). */
    public int anexarSeHabilitado(SolicitacaoEnvioEmail solicitacao, ParametroEnvioModel parametro) throws Exception {
        if (parametro == null || !parametro.isEnviarNota() || solicitacao.getNuNota() == null)
            return 0;

        NotaFiscalDados nota = JdbcUtil.comSessao(jdbc -> notaRepository.buscarDados(jdbc, solicitacao.getNuNota()));
        if (nota == null)
            throw new Exception("Nota " + solicitacao.getNuNota() + " vinculada ao envio não foi encontrada.");

        List<ArquivoAnexo> documentos;
        try {
            documentos = gerador.gerar(nota);
        } catch (Exception e) {
            throw new Exception("[NF " + solicitacao.getNuNota() + "] " + ExceptionNavigator.getLastNotEmptyMessage(e), e);
        }
        int gravados = anexador.anexarNoEnvio(solicitacao.getNuEnvio(), documentos);
        Log.info(getClass(), "NUENVIO=" + solicitacao.getNuEnvio() + ": " + gravados + " documento(s) da NF anexado(s).");
        return gravados;
    }
}
