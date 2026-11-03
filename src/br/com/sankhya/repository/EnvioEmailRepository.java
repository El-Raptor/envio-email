package br.com.sankhya.repository;

import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.model.SolicitacaoEnvioEmail;
import br.com.sankhya.util.JdbcUtil;
import com.sankhya.util.StringUtils;
import com.sankhya.util.TimeUtils;

import java.math.BigDecimal;
import java.util.List;

/**
 * Acesso à tabela de envios de e-mail (AD_TCPEDE).
 *
 * Controle de envio (campos adicionados para a ação agendada):
 * STATUSENVIO ('P' = Pendente, 'E' = Enviado, 'R' = Erro), DHENVIO e MSGERRO.
 */
public class EnvioEmailRepository {

    public static final String STATUS_PENDENTE = "P";
    public static final String STATUS_ENVIADO = "E";
    public static final String STATUS_ERRO = "R";

    /** Tamanho do campo AD_TCPEDE.MSGERRO. */
    private static final int TAM_MSGERRO = 4000;

    /** NUNOTA vinculado ao envio, ou null se não houver. */
    public BigDecimal buscarNuNota(JdbcWrapper jdbc, BigDecimal nuEnvio) throws Exception {
        return JdbcUtil.primeiro(jdbc,
                "SELECT NUNOTA FROM AD_TCPEDE WHERE NUENVIO = :NUENVIO",
                JdbcUtil.params("NUENVIO", nuEnvio),
                rs -> rs.getBigDecimal("NUNOTA"));
    }

    /** Envios (NUENVIO) vinculados à nota. Nenhum → lista vazia. */
    public List<BigDecimal> listarEnviosDaNota(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        return JdbcUtil.listar(jdbc,
                "SELECT NUENVIO FROM AD_TCPEDE WHERE NUNOTA = :NUNOTA",
                JdbcUtil.params("NUNOTA", nuNota),
                rs -> rs.getBigDecimal("NUENVIO"));
    }

    /** Envios pendentes (STATUSENVIO = 'P' ou vazio), do mais antigo para o mais novo. */
    public List<SolicitacaoEnvioEmail> listarPendentes(JdbcWrapper jdbc) throws Exception {
        return JdbcUtil.listar(jdbc,
                "SELECT NUENVIO, NUNOTA, CODMODELO, ASSUNTO, CORPO, DESTINATARIO "
                        + "  FROM AD_TCPEDE "
                        + " WHERE (STATUSENVIO = :PENDENTE OR STATUSENVIO IS NULL) "
                        + " ORDER BY NUENVIO",
                JdbcUtil.params("PENDENTE", STATUS_PENDENTE),
                rs -> new SolicitacaoEnvioEmail(
                        rs.getBigDecimal("NUENVIO"),
                        rs.getBigDecimal("NUNOTA"),
                        rs.getBigDecimal("CODMODELO"),
                        rs.getString("ASSUNTO"),
                        rs.getString("CORPO"),
                        StringUtils.isNotEmpty(rs.getString("DESTINATARIO")) ? rs.getString("DESTINATARIO").trim() : null));
    }

    public void marcarEnviado(JdbcWrapper jdbc, BigDecimal nuEnvio) throws Exception {
        JdbcUtil.executar(jdbc,
                "UPDATE AD_TCPEDE SET STATUSENVIO = :STATUS, DHENVIO = :AGORA, MSGERRO = NULL WHERE NUENVIO = :NUENVIO",
                JdbcUtil.params("STATUS", STATUS_ENVIADO, "AGORA", TimeUtils.getNow(), "NUENVIO", nuEnvio));
    }

    public void marcarErro(JdbcWrapper jdbc, BigDecimal nuEnvio, String mensagem) throws Exception {
        String msg = mensagem == null ? "Erro não identificado." : mensagem;
        if (msg.length() > TAM_MSGERRO) msg = msg.substring(0, TAM_MSGERRO);
        JdbcUtil.executar(jdbc,
                "UPDATE AD_TCPEDE SET STATUSENVIO = :STATUS, MSGERRO = :MSG WHERE NUENVIO = :NUENVIO",
                JdbcUtil.params("STATUS", STATUS_ERRO, "MSG", msg, "NUENVIO", nuEnvio));
    }
}