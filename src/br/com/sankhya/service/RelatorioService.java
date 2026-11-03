package br.com.sankhya.service;

import br.com.sankhya.jape.EntityFacade;
import br.com.sankhya.modelcore.util.AgendamentoRelatorioHelper;
import br.com.sankhya.modelcore.util.EntityFacadeFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Serviço responsável pela geração de relatórios formatados em PDF através do sistema Sankhya.
 *
 * <p><strong>Compatibilidade:</strong> Sankhya OM 4.35b128</p>
 *
 * @author Felipe Lopes (felipe.lopes@sankhya.com.br)
 * @since 05/08/2026
 */
public class RelatorioService {

    /**
     * Gera o arquivo PDF de um relatório formatado do Sankhya com base no número da nota fiscal.
     * <p>
     * O método constrói os parâmetros necessários (NUNOTA) e aciona o helper de
     * agendamento de relatórios do núcleo do sistema para obter o arquivo em array de bytes.
     *
     * @param nuRfe  Número de identificação do relatório formatado (NURFE).
     * @param nuNota Número único da Nota Fiscal, passado como parâmetro para o relatório.
     * @param codUsu Código numérico do usuário que está solicitando a geração do relatório.
     * @return Um array de bytes contendo o relatório gerado em formato PDF.
     * @throws Exception Caso o NURFE não seja fornecido, ou ocorram erros de formatação no helper.
     */
    public byte[] gerarPdfSankhya(BigDecimal nuRfe, BigDecimal nuNota, BigDecimal codUsu) throws Exception {
        if (nuRfe == null) {
            throw new Exception("Número do relatório (NURFE) não encontrado para a nota " + nuNota);
        }

        List<AgendamentoRelatorioHelper.ParametroRelatorio> params = new ArrayList<>();
        params.add(new AgendamentoRelatorioHelper.ParametroRelatorio(
                "NUNOTA", BigDecimal.class.getName(), nuNota
        ));

        EntityFacade dwfFacade = EntityFacadeFactory.getDWFFacade();
        return AgendamentoRelatorioHelper.getPrintableReport(nuRfe, params, codUsu, dwfFacade);
    }
}