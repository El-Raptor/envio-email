package br.com.sankhya.service;

import br.com.sankhya.model.Anexo;
import br.com.sankhya.util.AnalisadorDeBlob;
import br.com.sankhya.jape.EntityFacade;
import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.jape.sql.NativeSql;
import br.com.sankhya.modelcore.util.EntityFacadeFactory;

import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import javax.sql.rowset.serial.SerialBlob;

/**
 * Serviço responsável pela gestão de anexos no processo de envio de e-mails.
 *
 * Esta classe atua na camada de negócios orquestrando a busca de arquivos anexados
 * em tabelas customizadas (AD_TCPANX), a extração de seus metadados e o salvamento
 * (já limpos de cabeçalhos indevidos) nas tabelas nativas de anexos de mensagens do Sankhya.
 *
 * @author Felipe Salles Lopes <felipe.lopes@sankhya.com.br>
 */
public class AnexoService {

    /**
     * Realiza a busca de arquivos anexados atrelados a um registro específico de envio.
     * Consulta diretamente a tabela customizada AD_TCPANX via SQL Nativo (NativeSql).
     *
     * Durante a extração, utiliza o {@link AnalisadorDeBlob} para identificar
     * o nome original do arquivo e seu MIME Type a partir do cabeçalho do BLOB.
     *
     * @param nuEnvio O Número Único (ID) do registro de envio cujos anexos devem ser buscados.
     * @return Uma lista de objetos {@link Anexo}, com os metadados mapeados e uma cópia em memória (SerialBlob) do conteúdo.
     * @throws Exception Em caso de erro na execução da consulta SQL ou falha na leitura inicial dos objetos BLOB.
     */
    public List<Anexo> buscarAnexos(BigDecimal nuEnvio) throws Exception {
        List<Anexo> arquivos = new ArrayList<>();
        JdbcWrapper jdbc = null;
        NativeSql sql = null;
        ResultSet rs = null;

        try {
            EntityFacade entityFacade = EntityFacadeFactory.getDWFFacade();
            jdbc = entityFacade.getJdbcWrapper();
            jdbc.openSession();

            // Consulta os anexos da tabela customizada
            sql = new NativeSql(jdbc);
            sql.appendSql("SELECT ANEXO FROM AD_TCPANX WHERE NUENVIO = :NUENVIO");
            sql.setNamedParameter("NUENVIO", nuEnvio);

            rs = sql.executeQuery();
            AnalisadorDeBlob analisador = new AnalisadorDeBlob();

            // Itera sobre o ResultSet e extrai os metadados de cada BLOB encontrado
            while (rs.next()) {
                Blob arquivo = rs.getBlob("ANEXO");
                if (arquivo != null) {
                    // Copia o conteúdo para memória ENQUANTO a sessão está aberta.
                    // O Blob do driver (LOB locator) fica inválido após fechar ResultSet/sessão.
                    Blob arquivoEmMemoria = new SerialBlob(arquivo.getBytes(1, (int) arquivo.length()));
                    arquivos.add(new Anexo(analisador.analisar(arquivoEmMemoria), arquivoEmMemoria));
                }
            }
        } catch (Exception e) {
            throw new Exception("Falha ao consultar anexos da tabela AD_TCPANX (NUENVIO: " + nuEnvio + "). Detalhes: " + e.getMessage(), e);
        } finally {
            // Libera os recursos de banco de dados
            if (rs != null) rs.close();
            if (sql != null) NativeSql.releaseResources(sql);
            if (jdbc != null) JdbcWrapper.closeSession(jdbc);
        }
        return arquivos;
    }
}
