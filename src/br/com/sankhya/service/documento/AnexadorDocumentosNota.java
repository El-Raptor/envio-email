package br.com.sankhya.service.documento;

import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.repository.AnexoEnvioRepository;
import br.com.sankhya.repository.AnexoNotaRepository;
import br.com.sankhya.repository.EnvioEmailRepository;
import br.com.sankhya.util.FormatadorCampoArquivo;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;
import com.sankhya.util.CollectionUtils;

import java.math.BigDecimal;
import java.util.List;

/**
 * Grava os documentos gerados da nota no lugar certo:
 * - há envio(s) na AD_TCPEDE com o NUNOTA → anexos de cada envio (AD_TCPANX);
 * - não há → anexos da própria nota (TSIATA).
 *
 * Documento com o mesmo nome já anexado é substituído (ex.: nota aprovada de novo),
 * para não acumular versões. Anexos com outros nomes não são tocados.
 */
public class AnexadorDocumentosNota {

    private final EnvioEmailRepository envioRepository;
    private final AnexoEnvioRepository anexoEnvioRepository;
    private final AnexoNotaRepository anexoNotaRepository;

    public AnexadorDocumentosNota() {
        this(new EnvioEmailRepository(), new AnexoEnvioRepository(), new AnexoNotaRepository());
    }

    public AnexadorDocumentosNota(EnvioEmailRepository envioRepository,
                                  AnexoEnvioRepository anexoEnvioRepository,
                                  AnexoNotaRepository anexoNotaRepository) {
        this.envioRepository = envioRepository;
        this.anexoEnvioRepository = anexoEnvioRepository;
        this.anexoNotaRepository = anexoNotaRepository;
    }

    /** @return Quantidade de anexos gravados. */
    public int anexar(BigDecimal nuNota, BigDecimal codUsu, List<ArquivoAnexo> documentos) throws Exception {
        if (CollectionUtils.isEmpty(documentos))
            return 0;

        List<BigDecimal> envios = JdbcUtil.comSessao(jdbc -> envioRepository.listarEnviosDaNota(jdbc, nuNota));

        int gravados = 0;
        if (CollectionUtils.isEmpty(envios)) {
            for (ArquivoAnexo doc : documentos) {
                substituirNaNota(nuNota, codUsu, doc);
                gravados++;
            }
            Log.info(getClass(), "NUNOTA=" + nuNota + ": sem envio vinculado; " + gravados + " documento(s) anexado(s) à nota.");
        } else {
            for (BigDecimal nuEnvio : envios) {
                for (ArquivoAnexo doc : documentos) {
                    substituirNoEnvio(nuEnvio, doc);
                    gravados++;
                }
            }
            Log.info(getClass(), "NUNOTA=" + nuNota + ": " + gravados + " documento(s) anexado(s) ao(s) envio(s) " + envios);
        }
        return gravados;
    }

    /**
     * Grava os documentos num envio específico, substituindo os de mesmo nome.
     * @return Quantidade gravada.
     */
    public int anexarNoEnvio(BigDecimal nuEnvio, List<ArquivoAnexo> documentos) throws Exception {
        if (CollectionUtils.isEmpty(documentos))
            return 0;
        for (ArquivoAnexo doc : documentos)
            substituirNoEnvio(nuEnvio, doc);
        return documentos.size();
    }

    private void substituirNoEnvio(BigDecimal nuEnvio, ArquivoAnexo doc) throws Exception {
        BigDecimal nuAnexo = JdbcUtil.comSessao(jdbc -> {
            for (BigDecimal antigo : anexoEnvioRepository.buscarNuAnexosPorNome(jdbc, nuEnvio, doc.getNome()))
                anexoEnvioRepository.excluir(jdbc, nuEnvio, antigo);
            return anexoEnvioRepository.proximoNuAnexo(jdbc);
        });
        anexoEnvioRepository.inserir(nuAnexo, nuEnvio, FormatadorCampoArquivo.comCabecalho(doc));
    }

    private void substituirNaNota(BigDecimal nuNota, BigDecimal codUsu, ArquivoAnexo doc) throws Exception {
        JdbcUtil.comSessao(jdbc -> {
            anexoNotaRepository.excluirPorDescricao(jdbc, nuNota, doc.getNome());
            return null;
        });
        anexoNotaRepository.inserir(nuNota, codUsu, doc);
    }
}
