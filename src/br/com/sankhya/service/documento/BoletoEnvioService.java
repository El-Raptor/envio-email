package br.com.sankhya.service.documento;

import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.ParametroEnvioModel;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.util.Log;
import com.sankhya.util.ExceptionNavigator;

import java.util.Collections;

/**
 * Anexa ao envio o PDF dos boletos da nota, quando AD_TCPPAR.BOLETO = 'S'.
 * Gravado na AD_TCPANX como anexo automático (AUTOMATICO = 'S').
 */
public class BoletoEnvioService {

    private final GeradorBoletoNota gerador;
    private final AnexadorDocumentosNota anexador;

    public BoletoEnvioService() {
        this(new GeradorBoletoNota(), new AnexadorDocumentosNota());
    }

    public BoletoEnvioService(GeradorBoletoNota gerador, AnexadorDocumentosNota anexador) {
        this.gerador = gerador;
        this.anexador = anexador;
    }

    /** @return 1 se anexou o boleto; 0 se BOLETO = 'N', sem parâmetro, envio sem nota ou nota sem boleto gerado. */
    public int anexarSeHabilitado(SolicitacaoEnvioEmail solicitacao, ParametroEnvioModel parametro) throws Exception {
        if (parametro == null || !parametro.isEnviarBoleto())
            return 0;
        if (solicitacao.getNuNota() == null) {
            Log.info(getClass(), "NUENVIO=" + solicitacao.getNuEnvio()
                    + ": BOLETO = 'S', mas o envio não tem NUNOTA; boleto não gerado.");
            return 0;
        }

        ArquivoAnexo boleto;
        try {
            boleto = gerador.gerar(solicitacao.getNuNota());
        } catch (Exception e) {
            throw new Exception("[Boleto] " + ExceptionNavigator.getLastNotEmptyMessage(e), e);
        }
        if (boleto == null)
            return 0; // nota sem boleto gerado: o e-mail segue sem boleto
        int gravados = anexador.anexarNoEnvio(solicitacao.getNuEnvio(), Collections.singletonList(boleto));
        Log.info(getClass(), "NUENVIO=" + solicitacao.getNuEnvio() + ": boleto anexado como " + boleto.getNome());
        return gravados;
    }
}
