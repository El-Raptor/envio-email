package br.com.sankhya.service;

import br.com.sankhya.jape.vo.DynamicVO;
import br.com.sankhya.jape.wrapper.JapeFactory;
import br.com.sankhya.modelcore.util.DynamicEntityNames;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Monta o dicionário de variáveis de empresa (TSIEMP) e parceiro (TGFPAR) para templates.
 *
 * <p><strong>Compatibilidade:</strong> Sankhya OM 4.35b128</p>
 *
 * @author Felipe Lopes (felipe.lopes@sankhya.com.br)
 * @since 05/08/2026
 */
public class VariaveisTemplateQueryService {

    /**
     * Variáveis disponíveis: EMAIL_EMPRESA, NOME_EMPRESA, RAZAO_SOCIAL_EMPRESA, CNPJ_EMPRESA,
     * NOME_PARCEIRO, CPFCNPJ_PARCEIRO. Códigos null são ignorados; valores null viram "".
     */
    public Map<String, String> carregarVariaveis(BigDecimal codEmp, BigDecimal codParc) throws Exception {
        Map<String, String> variaveis = new HashMap<>();

        if (codEmp != null) {
            DynamicVO empVO = JapeFactory.dao(DynamicEntityNames.EMPRESA).findByPK(codEmp);
            if (empVO != null) {
                variaveis.put("EMAIL_EMPRESA", empVO.asString("EMAIL"));
                variaveis.put("NOME_EMPRESA", empVO.asString("NOMEFANTASIA"));
                variaveis.put("RAZAO_SOCIAL_EMPRESA", empVO.asString("RAZAOSOCIAL"));
                variaveis.put("CNPJ_EMPRESA", empVO.asString("CGC"));
            }
        }

        if (codParc != null) {
            DynamicVO parcVO = JapeFactory.dao(DynamicEntityNames.PARCEIRO).findByPK(codParc);
            if (parcVO != null) {
                variaveis.put("NOME_PARCEIRO", parcVO.asString("NOMEPARC"));
                variaveis.put("CPFCNPJ_PARCEIRO", parcVO.asString("CGC_CPF"));
            }
        }

        variaveis.replaceAll((k, v) -> v == null ? "" : v);
        return variaveis;
    }
}
