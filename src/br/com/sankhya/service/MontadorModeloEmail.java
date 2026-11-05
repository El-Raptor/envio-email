package br.com.sankhya.service;

import br.com.sankhya.model.ModeloEmail;
import br.com.sankhya.model.ParametroEnvioService;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.repository.ContaSmtpRepository;
import br.com.sankhya.service.template.ProvedorVariaveisTemplate;
import br.com.sankhya.service.template.VariaveisEmpresaParceiroProvider;
import br.com.sankhya.util.JdbcUtil;
import br.com.sankhya.util.Log;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Monta o {@link ModeloEmail} final de um envio:
 * 1. origem do texto: modelo da TSIMEM indicado no parâmetro do envio (AD_TCPPAR.CODMODELO)
 *    ou, sem modelo, assunto/corpo do próprio envio;
 * 2. conta SMTP: a do modelo ou, na falta, a padrão (TSISMTP.PADRAO = 'S');
 * 3. interpretação das variáveis {@code &{NOME}} no assunto e no corpo.
 */
public class MontadorModeloEmail {

    private final ModeloEmailQueryService modeloQueryService;
    private final ContaSmtpRepository contaSmtpRepository;
    private final TemplateParserService parserService;
    private final List<ProvedorVariaveisTemplate> provedoresVariaveis;

    public MontadorModeloEmail() {
        this(new ModeloEmailQueryService(),
                new ContaSmtpRepository(),
                new TemplateParserService(),
                Collections.<ProvedorVariaveisTemplate>singletonList(new VariaveisEmpresaParceiroProvider()));
    }

    /** Construtor com dependências explícitas (testes / novos provedores de variáveis). */
    public MontadorModeloEmail(ModeloEmailQueryService modeloQueryService,
                               ContaSmtpRepository contaSmtpRepository,
                               TemplateParserService parserService,
                               List<ProvedorVariaveisTemplate> provedoresVariaveis) {
        this.modeloQueryService = modeloQueryService;
        this.contaSmtpRepository = contaSmtpRepository;
        this.parserService = parserService;
        this.provedoresVariaveis = provedoresVariaveis;
    }

    /**
     * @param parametro Parâmetro do envio (AD_TCPPAR); null = envio sem parâmetro.
     */
    public ModeloEmail montar(SolicitacaoEnvioEmail solicitacao, ParametroEnvioService parametro) throws Exception {
        ModeloEmail modelo = obterModeloBase(solicitacao, parametro);
        modelo = garantirContaSmtp(modelo);
        return interpretarVariaveis(modelo, solicitacao);
    }

    private ModeloEmail obterModeloBase(SolicitacaoEnvioEmail solicitacao, ParametroEnvioService parametro) throws Exception {
        BigDecimal codModelo = parametro != null ? parametro.getCodModelo() : null;
        if (codModelo != null) {
            ModeloEmail modelo = modeloQueryService.buscarModelo(codModelo);
            if (modelo == null)
                throw new Exception("Modelo de e-mail " + codModelo + " (parâmetro " + parametro.getNuPar()
                        + " - " + parametro.getDescricao() + ") não encontrado na TSIMEM.");
            return modelo;
        }

        return new ModeloEmail(
                solicitacao.getAssunto() != null ? solicitacao.getAssunto() : "Sem Assunto",
                solicitacao.getCorpo() != null ? solicitacao.getCorpo() : "",
                null,
                null);
    }

    private ModeloEmail garantirContaSmtp(ModeloEmail modelo) throws Exception {
        if (modelo.getCodSmtp() != null)
            return modelo;

        BigDecimal contaPadrao = JdbcUtil.comSessao(contaSmtpRepository::buscarContaPadrao);
        if (contaPadrao == null || BigDecimal.ZERO.compareTo(contaPadrao) == 0)
            throw new Exception("Nenhuma conta SMTP informada no modelo e nenhuma conta padrão (TSISMTP.PADRAO = 'S') cadastrada.");

        return modelo.comContaSmtp(contaPadrao);
    }

    private ModeloEmail interpretarVariaveis(ModeloEmail modelo, SolicitacaoEnvioEmail solicitacao) throws Exception {
        Map<String, String> variaveis = new HashMap<>();
        for (ProvedorVariaveisTemplate provedor : provedoresVariaveis)
            variaveis.putAll(provedor.carregar(solicitacao));

        String assunto = parserService.processar(modelo.getAssunto(), variaveis);
        String conteudo = parserService.processar(modelo.getConteudo(), variaveis);

        Set<String> pendentes = new LinkedHashSet<>(parserService.variaveisNaoResolvidas(assunto));
        pendentes.addAll(parserService.variaveisNaoResolvidas(conteudo));
        if (!pendentes.isEmpty())
            Log.info(getClass(), "NUENVIO=" + solicitacao.getNuEnvio()
                    + ": variáveis sem valor (ficaram no texto): " + pendentes);

        return modelo.comTextos(assunto, conteudo);
    }
}
