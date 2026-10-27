package br.com.sankhya.service;

import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.repository.AnexoEnvioRepository;
import br.com.sankhya.repository.EnvioEmailRepository;
import br.com.sankhya.repository.ParametroRepository;
import br.com.sankhya.service.fonte.FonteAnexoNota;
import br.com.sankhya.service.fonte.LocalizadorArquivoTsiata;
import br.com.sankhya.service.fonte.TsianxFonteAnexo;
import br.com.sankhya.service.fonte.TsiataFonteAnexo;
import br.com.sankhya.util.FormatadorCampoArquivo;
import br.com.sankhya.util.HashUtil;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Copia os anexos da nota vinculada ao envio (AD_TCPEDE.NUNOTA) para AD_TCPANX.
 *
 * Só orquestra: as origens ficam nas {@link FonteAnexoNota}, o acesso a dados nos
 * repositórios e a formatação no {@link FormatadorCampoArquivo}.
 *
 * Anexos repetidos são detectados pelo hash SHA-256 do conteúdo, independentemente do nome.
 */
public class AnexoNotaService {

    private final EnvioEmailRepository envioRepository;
    private final AnexoEnvioRepository anexoEnvioRepository;
    private final List<FonteAnexoNota> fontes;

    public AnexoNotaService() {
        this(new EnvioEmailRepository(), new AnexoEnvioRepository(), fontesPadrao());
    }

    /** Construtor com dependências explícitas (testes / outras origens). */
    public AnexoNotaService(EnvioEmailRepository envioRepository,
                            AnexoEnvioRepository anexoEnvioRepository,
                            List<FonteAnexoNota> fontes) {
        this.envioRepository = envioRepository;
        this.anexoEnvioRepository = anexoEnvioRepository;
        this.fontes = fontes;
    }

    private static List<FonteAnexoNota> fontesPadrao() {
        ParametroRepository parametros = new ParametroRepository();
        return Arrays.<FonteAnexoNota>asList(
                new TsiataFonteAnexo(parametros, new LocalizadorArquivoTsiata()),
                new TsianxFonteAnexo(parametros));
    }

    /**
     * Copia os anexos da nota vinculada ao envio.
     *
     * @return Quantidade copiada (0 se não houver nota, anexos ou se todos já existirem).
     */
    public int copiarAnexosDoEnvio(BigDecimal nuEnvio) throws Exception {
        if (nuEnvio == null)
            throw new IllegalArgumentException("NUENVIO é obrigatório.");

        BigDecimal nuNota = JdbcUtil.comSessao(jdbc -> envioRepository.buscarNuNota(jdbc, nuEnvio));
        Log.info(getClass(), "NUENVIO=" + nuEnvio + " -> NUNOTA=" + nuNota);
        if (nuNota == null)
            return 0;

        return copiarAnexosDaNota(nuNota, nuEnvio);
    }

    /** Copia para o envio os anexos da nota que ainda não estão nele. */
    public int copiarAnexosDaNota(BigDecimal nuNota, BigDecimal nuEnvio) throws Exception {
        List<ArquivoAnexo> novos = JdbcUtil.comSessao(jdbc -> {
            List<ArquivoAnexo> daNota = new ArrayList<>();
            for (FonteAnexoNota fonte : fontes)
                daNota.addAll(fonte.buscar(jdbc, nuNota));

            if (daNota.isEmpty())
                return Collections.<ArquivoAnexo>emptyList();

            return descartarRepetidos(daNota, anexoEnvioRepository.listarHashesDoEnvio(jdbc, nuEnvio));
        });

        if (novos.isEmpty())
            return 0;

        BigDecimal nuAnexo = JdbcUtil.comSessao(anexoEnvioRepository::proximoNuAnexo);
        for (ArquivoAnexo arquivo : novos) {
            anexoEnvioRepository.inserir(nuAnexo, nuEnvio, FormatadorCampoArquivo.comCabecalho(arquivo));
            Log.info(getClass(), "Copiado: " + arquivo.getNome() + " -> NUANEXO=" + nuAnexo);
            nuAnexo = nuAnexo.add(BigDecimal.ONE);
        }
        return novos.size();
    }

    /**
     * Mantém só os anexos cujo conteúdo ainda não existe no envio.
     * Também descarta repetições entre as próprias fontes (mesmo arquivo na TSIATA e na TSIANX).
     */
    private List<ArquivoAnexo> descartarRepetidos(List<ArquivoAnexo> candidatos, Set<String> hashesExistentes)
            throws Exception {
        List<ArquivoAnexo> novos = new ArrayList<>();
        for (ArquivoAnexo arquivo : candidatos) {
            if (hashesExistentes.add(HashUtil.sha256(arquivo.getBytes()))) {
                novos.add(arquivo);
            } else {
                Log.info(getClass(), "Ignorado (conteúdo já existe no envio): " + arquivo.getNome());
            }
        }
        return novos;
    }
}