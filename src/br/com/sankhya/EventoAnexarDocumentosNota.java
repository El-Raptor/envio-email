package br.com.sankhya;

import br.com.sankhya.extensions.eventoprogramavel.EventoProgramavelJava;
import br.com.sankhya.jape.core.JapeSession;
import br.com.sankhya.jape.event.PersistenceEvent;
import br.com.sankhya.jape.event.TransactionContext;
import br.com.sankhya.jape.vo.DynamicVO;
import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.NotaFiscalDados;
import br.com.sankhya.modelcore.comercial.AtributosRegras;
import br.com.sankhya.service.documento.AnexadorDocumentosNota;
import br.com.sankhya.service.documento.GeradorDocumentosNota;
import br.com.sankhya.util.Log;
import com.sankhya.util.ExceptionNavigator;

import java.util.List;

/**
 * Evento programável da TGFCAB (CabecalhoNota): na aprovação da nota, gera o PDF
 * (relatório formatado) e o XML da NF-e e os anexa:
 * - aos envios de e-mail (AD_TCPANX) que tenham esse NUNOTA na AD_TCPEDE; ou
 * - à própria nota (TSIATA), se não houver envio vinculado.
 *
 * Substitui o antigo EnvioEmail, que enviava o e-mail direto.
 *
 * Nunca impede a aprovação: qualquer falha ao gerar/anexar fica só no log.
 *
 * <p><strong>Compatibilidade:</strong> Sankhya OM 4.35b128</p>
 */
public class EventoAnexarDocumentosNota implements EventoProgramavelJava {

    private final GeradorDocumentosNota gerador;
    private final AnexadorDocumentosNota anexador;

    public EventoAnexarDocumentosNota() {
        this(new GeradorDocumentosNota(), new AnexadorDocumentosNota());
    }

    public EventoAnexarDocumentosNota(GeradorDocumentosNota gerador, AnexadorDocumentosNota anexador) {
        this.gerador = gerador;
        this.anexador = anexador;
    }

    @Override
    @SuppressWarnings("deprecation") // AtributosRegras.APROVANDO está @Deprecated na 4.35
    public void beforeUpdate(PersistenceEvent event) throws Exception {
        // Só no contexto de aprovação da nota
        if (JapeSession.getProperty(AtributosRegras.APROVANDO) == null)
            return;

        DynamicVO cabVO = (DynamicVO) event.getVo();
        NotaFiscalDados nota = new NotaFiscalDados(
                cabVO.asBigDecimal("NUNOTA"),
                cabVO.asBigDecimal("CODUSU"),
                cabVO.asBigDecimal("CODPARC"),
                cabVO.asBigDecimal("CODEMP"));

        // Nunca propaga erro: a aprovação da nota não pode depender dos anexos.
        // Throwable cobre também erros de classe/jar ausente (NoClassDefFoundError).
        try {
            List<ArquivoAnexo> documentos = gerador.gerar(nota);
            anexador.anexar(nota.getNuNota(), nota.getCodUsu(), documentos);
        } catch (Throwable e) {
            Log.info(getClass(), "Falha ao anexar PDF/XML da nota " + nota.getNuNota()
                    + " (a nota segue normalmente): " + ExceptionNavigator.getLastNotEmptyMessage(e));
            e.printStackTrace();
        }
    }

    @Override
    public void afterUpdate(PersistenceEvent event) throws Exception {
    }

    @Override
    public void beforeInsert(PersistenceEvent event) throws Exception {
    }

    @Override
    public void beforeDelete(PersistenceEvent event) throws Exception {
    }

    @Override
    public void afterInsert(PersistenceEvent event) throws Exception {
    }

    @Override
    public void afterDelete(PersistenceEvent event) throws Exception {
    }

    @Override
    public void beforeCommit(TransactionContext tranCtx) throws Exception {
    }
}
