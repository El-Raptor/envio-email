package br.com.sankhya.service;

import br.com.sankhya.model.ArquivoAnexo;
import br.com.sankhya.model.ParametroEnvioService;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.AnexoEnvioRepository;
import br.com.sankhya.repository.EnvioEmailRepository;
import br.com.sankhya.repository.LaudoRepository;
import br.com.sankhya.repository.ParametroRepository;
import br.com.sankhya.service.fonte.FonteAnexoNota;
import br.com.sankhya.service.fonte.LeitorAnexoSistema;
import br.com.sankhya.service.fonte.LocalizadorArquivoTsiata;
import br.com.sankhya.service.fonte.TermoConformidadeFonteAnexo;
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
 * Copia os anexos da nota vinculada ao envio (AD_TCPEDE.NUNOTA) para AD_TCPANX,
 * conforme os flags do parâmetro do envio (AD_TCPPAR).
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
        LeitorAnexoSistema leitorAnexoSistema = new LeitorAnexoSistema(parametros);
        return Arrays.<FonteAnexoNota>asList(
                new TsiataFonteAnexo(parametros, new LocalizadorArquivoTsiata()),
                new TsianxFonteAnexo(leitorAnexoSistema),
                new TermoConformidadeFonteAnexo(new LaudoRepository(), leitorAnexoSistema));
    }

    /**
     * Copia para o envio os anexos da nota vinculada, só das fontes habilitadas no parâmetro
     * (ANEXO_NOTA → anexos da nota; ANEXO_REGAMOSTRA → termo de conformidade).
     *
     * @return Quantidade copiada (0 sem nota, sem parâmetro, sem fonte habilitada ou sem anexo novo).
     */
    public int copiarAnexos(SolicitacaoEnvioEmail solicitacao, ParametroEnvioService parametro) throws Exception {
        BigDecimal nuNota = solicitacao.getNuNota();
        BigDecimal nuEnvio = solicitacao.getNuEnvio();
        if (nuNota == null)
            return 0;

        List<FonteAnexoNota> habilitadas = new ArrayList<>();
        for (FonteAnexoNota fonte : fontes)
            if (fonte.habilitada(parametro)) habilitadas.add(fonte);

        Log.info(getClass(), "NUENVIO=" + nuEnvio + " NUNOTA=" + nuNota + " -> fontes habilitadas: " + nomes(habilitadas));
        if (habilitadas.isEmpty())
            return 0;

        List<ArquivoAnexo> novos = JdbcUtil.comSessao(jdbc -> {
            List<ArquivoAnexo> daNota = new ArrayList<>();
            for (FonteAnexoNota fonte : habilitadas)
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

    private static List<String> nomes(List<FonteAnexoNota> fontes) {
        List<String> nomes = new ArrayList<>();
        for (FonteAnexoNota f : fontes) nomes.add(f.getClass().getSimpleName());
        return nomes;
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
