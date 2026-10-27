package br.com.sankhya.service;

import br.com.sankhya.jape.EntityFacade;
import br.com.sankhya.jape.dao.JdbcWrapper;
import br.com.sankhya.jape.sql.NativeSql;
import br.com.sankhya.jape.wrapper.JapeFactory;
import br.com.sankhya.jape.wrapper.JapeWrapper;
import br.com.sankhya.model.FileInfo;
import br.com.sankhya.modelcore.util.EntityFacadeFactory;
import br.com.sankhya.util.AnalisadorDeBlob;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigDecimal;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Blob;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Copia os anexos vinculados a uma nota (TGFCAB / itens TGFITE) para a tabela AD_TCPANX,
 * no mesmo formato de campo-arquivo do Sankhya (cabeçalho __start_fileinformation__),
 * para que {@link AnalisadorDeBlob} e {@link BlobService} continuem funcionando.
 *
 * Origens consultadas:
 * 1. TSIATA (TIPO N = nota, I = itens) — conteúdo no BLOB (CONTEUDO) ou em disco,
 *    conforme o parâmetro GUARDAANEXOBD. Em disco, ARQUIVO guarda só o nome e o arquivo
 *    fica em {pasta do usuário}/SankhyaW/Anexos (com subpastas ano/mês/dia);
 * 2. TSIANX (anexos do "clipe"/AnexoSistema) — sempre em disco (base lida da TSIPAR):
 *    {FREPBASEFOLDER}/Sistema/Anexos/{NOMEINSTANCIA}/{CHAVEARQUIVO}.
 *
 * Vínculo envio → nota: AD_TCPEDE.NUNOTA (registro de envio identificado por NUENVIO).
 * Envio sem nota vinculada ou nota sem anexo → nada é feito (retorna 0).
 */
public class AnexoNotaService {

    // ===================== CONFIRMAR NA SUA BASE =====================
    /** TSIATA.TIPO considerados: N = anexos da nota, I = anexos dos itens. */
    private static final String[] TIPOS_TSIATA_NOTA = {"N", "I"};
    /** Pasta usada pelo GUARDAANEXOBD = Diretório: {pasta do usuário do servidor}/SankhyaW/Anexos. */
    private static final String PASTA_ANEXOS_USUARIO =
            System.getProperty("user.home") + File.separator + "SankhyaW" + File.separator + "Anexos";
    /** Instâncias do AnexoSistema (TSIANX.NOMEINSTANCIA) consideradas. */
    private static final String[] INSTANCIAS_TSIANX = {"ItemNota", "CabecalhoNota"};
    /** Nome da instância da tabela AD_TCPANX no dicionário (TDDINS.NOMEINSTANCIA). */
    private static final String INSTANCIA_AD_TCPANX = "AD_TCPANX";
    /** PK de AD_TCPANX (campos: NUANEXO, NUENVIO, ANEXO). */
    private static final String CAMPO_SEQ_AD_TCPANX = "NUANEXO";
    // =================================================================

    private static void log(String msg) {
        System.out.println("[AnexoNotaService] " + msg); // standalone.log / server.log
    }

    private static final String TAG_INICIO = "__start_fileinformation__";
    private static final String TAG_FIM = "__end_fileinformation__";

    /** Arquivo lido da origem, ainda sem cabeçalho. */
    private static class ArquivoOrigem {
        final String nome;
        final String mimeType;
        final byte[] bytes;

        ArquivoOrigem(String nome, String mimeType, byte[] bytes) {
            this.nome = nome;
            this.mimeType = mimeType;
            this.bytes = bytes;
        }
    }

    /**
     * Busca a nota vinculada ao envio (AD_TCPEDE.NUNOTA) e copia os anexos dela
     * para AD_TCPANX.
     *
     * @param nuEnvio Registro de envio (AD_TCPEDE.NUENVIO).
     * @return Quantidade de anexos copiados (0 se não houver nota vinculada ou anexos).
     */
    public int copiarAnexosDoEnvio(BigDecimal nuEnvio) throws Exception {
        if (nuEnvio == null)
            throw new IllegalArgumentException("NUENVIO é obrigatório.");

        BigDecimal nuNota = buscarNotaDoEnvio(nuEnvio);
        log("NUENVIO=" + nuEnvio + " -> NUNOTA=" + nuNota);
        if (nuNota == null)
            return 0;

        return copiarAnexosDaNota(nuNota, nuEnvio);
    }

    /**
     * Retorna o NUNOTA vinculado ao envio em AD_TCPEDE, ou null se vazio.
     */
    public BigDecimal buscarNotaDoEnvio(BigDecimal nuEnvio) throws Exception {
        JdbcWrapper jdbc = null;
        NativeSql sql = null;
        ResultSet rs = null;
        try {
            jdbc = EntityFacadeFactory.getDWFFacade().getJdbcWrapper();
            jdbc.openSession();
            sql = new NativeSql(jdbc);
            sql.appendSql("SELECT NUNOTA FROM AD_TCPEDE WHERE NUENVIO = :NUENVIO");
            sql.setNamedParameter("NUENVIO", nuEnvio);
            rs = sql.executeQuery();
            return rs.next() ? rs.getBigDecimal("NUNOTA") : null;
        } finally {
            if (rs != null) rs.close();
            NativeSql.releaseResources(sql);
            if (jdbc != null) JdbcWrapper.closeSession(jdbc);
        }
    }

    /**
     * Copia para AD_TCPANX os anexos da nota que ainda não estão lá.
     *
     * @param nuNota  Número único da nota (TGFCAB.NUNOTA).
     * @param nuEnvio Registro de envio de destino (AD_TCPANX.NUENVIO).
     * @return Quantidade de anexos copiados (0 se a nota não tiver anexos).
     */
    public int copiarAnexosDaNota(BigDecimal nuNota, BigDecimal nuEnvio) throws Exception {
        if (nuNota == null || nuEnvio == null)
            throw new IllegalArgumentException("NUNOTA e NUENVIO são obrigatórios.");

        List<ArquivoOrigem> arquivos = new ArrayList<>();
        Set<String> jaExistentes;

        JdbcWrapper jdbc = null;
        try {
            EntityFacade facade = EntityFacadeFactory.getDWFFacade();
            jdbc = facade.getJdbcWrapper();
            jdbc.openSession();

            List<ArquivoOrigem> daTsiata = lerTsiata(jdbc, nuNota);
            List<ArquivoOrigem> daTsianx = lerTsianx(jdbc, nuNota);
            log("NUNOTA=" + nuNota + " -> TSIATA: " + daTsiata.size() + " | TSIANX: " + daTsianx.size());
            arquivos.addAll(daTsiata);
            arquivos.addAll(daTsianx);

            if (daTsiata.isEmpty())
                diagnosticarTsiata(jdbc, nuNota);

            if (arquivos.isEmpty())
                return 0;

            jaExistentes = chavesExistentes(jdbc, nuEnvio);
        } finally {
            if (jdbc != null) JdbcWrapper.closeSession(jdbc);
        }

        int copiados = 0;
        BigDecimal proximaSeq = CAMPO_SEQ_AD_TCPANX != null ? proximaSequencia(nuEnvio) : null;
        JapeWrapper dao = JapeFactory.dao(INSTANCIA_AD_TCPANX);

        for (ArquivoOrigem arq : arquivos) {
            // Evita duplicar ao clicar o botão mais de uma vez
            if (!jaExistentes.add(chave(arq.nome, arq.bytes.length))) {
                log("Ignorado (já existe na AD_TCPANX): " + arq.nome + " (" + arq.bytes.length + " bytes)");
                continue;
            }

            byte[] conteudo = montarConteudoComCabecalho(arq);

            if (CAMPO_SEQ_AD_TCPANX != null) {
                dao.create()
                        .set("NUENVIO", nuEnvio)
                        .set(CAMPO_SEQ_AD_TCPANX, proximaSeq)
                        .set("ANEXO", conteudo)
                        .save();
                proximaSeq = proximaSeq.add(BigDecimal.ONE);
            } else {
                dao.create()
                        .set("NUENVIO", nuEnvio)
                        .set("ANEXO", conteudo)
                        .save();
            }
            copiados++;
            log("Copiado para AD_TCPANX: " + arq.nome + " (" + arq.bytes.length + " bytes)");
        }
        return copiados;
    }

    // ------------------------------------------------------------------ TSIATA

    private List<ArquivoOrigem> lerTsiata(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        List<ArquivoOrigem> lista = new ArrayList<>();
        NativeSql sql = null;
        ResultSet rs = null;
        try {
            // Lido antes da query principal: evita duas consultas abertas na mesma conexão
            String frepBase = buscarParametroTexto(jdbc, "FREPBASEFOLDER");

            sql = new NativeSql(jdbc);
            sql.appendSql("SELECT TIPO, DESCRICAO, ARQUIVO, IDENTIFICACAOARQUIVO, TIPOCONTEUDO, ");
            sql.appendSql("       DTINCLUSAO, DTALTER, CONTEUDO ");
            sql.appendSql("  FROM TSIATA ");
            sql.appendSql(" WHERE CODATA = :NUNOTA AND TIPO IN (" + placeholders("TIPO", TIPOS_TSIATA_NOTA.length) + ")");
            sql.setNamedParameter("NUNOTA", nuNota);
            for (int i = 0; i < TIPOS_TSIATA_NOTA.length; i++)
                sql.setNamedParameter("TIPO" + i, TIPOS_TSIATA_NOTA[i]);
            rs = sql.executeQuery();

            while (rs.next()) {
                String arquivo = rs.getString("ARQUIVO");
                String identificacao = rs.getString("IDENTIFICACAOARQUIVO");
                String descricao = rs.getString("DESCRICAO");
                Blob conteudo = rs.getBlob("CONTEUDO");

                log("TSIATA encontrado: TIPO=" + rs.getString("TIPO") + " | DESCRICAO=" + descricao
                        + " | ARQUIVO=" + arquivo + " | IDENTIFICACAOARQUIVO=" + identificacao
                        + " | BLOB=" + (conteudo != null ? conteudo.length() + " bytes" : "null"));

                byte[] bytes;
                if (conteudo != null && conteudo.length() > 0) {
                    bytes = conteudo.getBytes(1, (int) conteudo.length()); // GUARDAANEXOBD = Banco
                } else {
                    // GUARDAANEXOBD = Diretório: ARQUIVO guarda só o nome; localizar o arquivo físico
                    Timestamp data = rs.getTimestamp("DTINCLUSAO") != null
                            ? rs.getTimestamp("DTINCLUSAO") : rs.getTimestamp("DTALTER");
                    File fisico = localizarArquivoTsiata(identificacao, arquivo, data, frepBase);
                    bytes = fisico != null ? lerArquivoDisco(fisico.getPath()) : null;
                }
                if (bytes == null) continue;

                // ARQUIVO tem o nome com extensão; DESCRICAO pode ser só um rótulo ("138", "CNH")
                String nome = nomeArquivo(arquivo != null ? new File(arquivo.trim()).getName() : null, descricao);
                String mime = mimePorTipoConteudo(rs.getString("TIPOCONTEUDO"), nome);
                lista.add(new ArquivoOrigem(nome, mime, bytes));
            }
        } finally {
            if (rs != null) rs.close();
            NativeSql.releaseResources(sql);
        }
        return lista;
    }

    /**
     * Quando o filtro não acha nada, lista no log o que existe na TSIATA para esse
     * CODATA (sem filtrar TIPO), para descobrir o TIPO/chave corretos.
     */
    private void diagnosticarTsiata(JdbcWrapper jdbc, BigDecimal nuNota) {
        NativeSql sql = null;
        ResultSet rs = null;
        try {
            sql = new NativeSql(jdbc);
            sql.appendSql("SELECT CODATA, TIPO, SEQUENCIA, DESCRICAO, ARQUIVO FROM TSIATA WHERE CODATA = :NUNOTA");
            sql.setNamedParameter("NUNOTA", nuNota);
            rs = sql.executeQuery();
            int qtd = 0;
            while (rs.next()) {
                qtd++;
                log("DIAGNÓSTICO TSIATA: TIPO=" + rs.getString("TIPO") + " | SEQUENCIA=" + rs.getString("SEQUENCIA")
                        + " | DESCRICAO=" + rs.getString("DESCRICAO") + " | ARQUIVO=" + rs.getString("ARQUIVO"));
            }
            log("DIAGNÓSTICO TSIATA: " + qtd + " linha(s) com CODATA=" + nuNota
                    + " (filtro atual TIPO IN " + java.util.Arrays.toString(TIPOS_TSIATA_NOTA) + ")");
        } catch (Exception e) {
            log("DIAGNÓSTICO TSIATA falhou: " + e.getMessage());
        } finally {
            try { if (rs != null) rs.close(); } catch (Exception ignored) { }
            NativeSql.releaseResources(sql);
        }
    }

    // ------------------------------------------------------------------ TSIANX

    private List<ArquivoOrigem> lerTsianx(JdbcWrapper jdbc, BigDecimal nuNota) throws Exception {
        List<ArquivoOrigem> lista = new ArrayList<>();
        String baseRepositorio = buscarParametroTexto(jdbc, "FREPBASEFOLDER");
        if (baseRepositorio == null || baseRepositorio.trim().isEmpty()) {
            System.out.println("[AnexoNotaService] FREPBASEFOLDER vazio; anexos da TSIANX ignorados.");
            return lista;
        }

        NativeSql sql = null;
        ResultSet rs = null;
        try {
            sql = new NativeSql(jdbc);
            sql.appendSql("SELECT NOMEINSTANCIA, CHAVEARQUIVO, NOMEARQUIVO ");
            sql.appendSql("  FROM TSIANX ");
            sql.appendSql(" WHERE NOMEINSTANCIA IN (" + placeholders(INSTANCIAS_TSIANX.length) + ") ");
            // PK simples (CabecalhoNota) = "NUNOTA"; composta (ItemNota) = "NUNOTA_SEQUENCIA"
            sql.appendSql("   AND (PKREGISTRO = :PK OR PKREGISTRO LIKE :PKLIKE ESCAPE '!')");
            for (int i = 0; i < INSTANCIAS_TSIANX.length; i++)
                sql.setNamedParameter("INST" + i, INSTANCIAS_TSIANX[i]);
            sql.setNamedParameter("PK", nuNota.toPlainString());
            sql.setNamedParameter("PKLIKE", nuNota.toPlainString() + "!_%"); // '_' literal
            rs = sql.executeQuery();

            while (rs.next()) {
                File f = new File(new File(new File(baseRepositorio, "Sistema"), "Anexos"),
                        rs.getString("NOMEINSTANCIA") + File.separator + rs.getString("CHAVEARQUIVO"));
                byte[] bytes = lerArquivoDisco(f.getPath());
                if (bytes == null) continue;

                String nome = nomeArquivo(rs.getString("NOMEARQUIVO"), f.getName());
                lista.add(new ArquivoOrigem(nome, mimePorNome(nome), bytes));
            }
        } finally {
            if (rs != null) rs.close();
            NativeSql.releaseResources(sql);
        }
        return lista;
    }

    /**
     * Lê um parâmetro de texto direto da TSIPAR (valor global, CODUSU = 0).
     * Substitui MGECoreParameter, que exige jars extras no classpath de compilação.
     */
    private String buscarParametroTexto(JdbcWrapper jdbc, String chave) throws Exception {
        NativeSql sql = null;
        ResultSet rs = null;
        try {
            sql = new NativeSql(jdbc);
            sql.appendSql("SELECT TEXTO FROM TSIPAR WHERE CHAVE = :CHAVE AND CODUSU = 0");
            sql.setNamedParameter("CHAVE", chave);
            rs = sql.executeQuery();
            return rs.next() ? rs.getString("TEXTO") : null;
        } finally {
            if (rs != null) rs.close();
            NativeSql.releaseResources(sql);
        }
    }

    // ------------------------------------------------------------------ AD_TCPANX

    /** Nome+tamanho dos anexos já gravados no envio, para não duplicar. */
    private Set<String> chavesExistentes(JdbcWrapper jdbc, BigDecimal nuEnvio) throws Exception {
        Set<String> chaves = new HashSet<>();
        NativeSql sql = null;
        ResultSet rs = null;
        BlobService blobService = new BlobService();
        AnalisadorDeBlob analisador = new AnalisadorDeBlob();
        try {
            sql = new NativeSql(jdbc);
            sql.appendSql("SELECT ANEXO FROM AD_TCPANX WHERE NUENVIO = :NUENVIO");
            sql.setNamedParameter("NUENVIO", nuEnvio);
            rs = sql.executeQuery();
            while (rs.next()) {
                Blob b = rs.getBlob("ANEXO");
                if (b == null) continue;
                FileInfo info = analisador.analisar(b);
                chaves.add(chave(info.getNome(), blobService.extrairBytesLimpos(b).length));
            }
        } finally {
            if (rs != null) rs.close();
            NativeSql.releaseResources(sql);
        }
        return chaves;
    }

    private BigDecimal proximaSequencia(BigDecimal nuEnvio) throws Exception {
        JdbcWrapper jdbc = null;
        NativeSql sql = null;
        ResultSet rs = null;
        try {
            jdbc = EntityFacadeFactory.getDWFFacade().getJdbcWrapper();
            jdbc.openSession();
            sql = new NativeSql(jdbc);
            // MAX da tabela inteira: o NUANEXO gerado é único tanto se a PK for só NUANEXO
            // quanto se for composta (NUENVIO + NUANEXO).
            sql.appendSql("SELECT MAX(" + CAMPO_SEQ_AD_TCPANX + ") AS ULT FROM AD_TCPANX");
            rs = sql.executeQuery();
            BigDecimal ult = rs.next() ? rs.getBigDecimal("ULT") : null;
            return (ult == null ? BigDecimal.ZERO : ult).add(BigDecimal.ONE);
        } finally {
            if (rs != null) rs.close();
            NativeSql.releaseResources(sql);
            if (jdbc != null) JdbcWrapper.closeSession(jdbc);
        }
    }

    /** Monta o conteúdo no formato de campo-arquivo do Sankhya: cabeçalho JSON + bytes. */
    private byte[] montarConteudoComCabecalho(ArquivoOrigem arq) throws Exception {
        String nomeSeguro = arq.nome.replace("\"", "'");
        String cabecalho = TAG_INICIO
                + "{\"name\":\"" + nomeSeguro + "\","
                + "\"size\":" + arq.bytes.length + ","
                + "\"type\":\"" + arq.mimeType + "\"}"
                + TAG_FIM;

        ByteArrayOutputStream out = new ByteArrayOutputStream(cabecalho.length() + arq.bytes.length);
        out.write(cabecalho.getBytes(StandardCharsets.UTF_8));
        out.write(arq.bytes);
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ utilitários

    /**
     * Localiza o arquivo físico de um anexo da TSIATA gravado em diretório.
     * Ordem: caminho absoluto → pasta base direta → subpasta ano/mês/dia da inclusão →
     * busca pelo nome nas subpastas (mais recente primeiro).
     */
    private File localizarArquivoTsiata(String identificacao, String arquivo, Timestamp data, String frepBase) {
        List<String> nomes = new ArrayList<>();
        if (identificacao != null && !identificacao.trim().isEmpty()) nomes.add(identificacao.trim());
        if (arquivo != null && !arquivo.trim().isEmpty()) nomes.add(arquivo.trim());
        if (nomes.isEmpty()) return null;

        // 1. Já é um caminho absoluto válido
        for (String n : nomes) {
            File f = new File(n);
            if (f.isAbsolute() && f.isFile()) return f;
        }

        List<File> bases = new ArrayList<>();
        bases.add(new File(PASTA_ANEXOS_USUARIO));
        if (frepBase != null && !frepBase.trim().isEmpty())
            bases.add(new File(new File(frepBase.trim(), "SankhyaW"), "Anexos"));

        List<String> subpastasData = new ArrayList<>();
        if (data != null) {
            subpastasData.add(new java.text.SimpleDateFormat("yyyy" + File.separator + "MM" + File.separator + "dd").format(data));
            subpastasData.add(new java.text.SimpleDateFormat("yyyy" + File.separator + "M" + File.separator + "d").format(data));
        }

        for (File base : bases) {
            if (!base.isDirectory()) {
                log("Pasta de anexos não existe: " + base.getPath());
                continue;
            }
            for (String n : nomes) {
                String nomeSimples = new File(n).getName();
                // 2. Direto na base
                File f = new File(base, nomeSimples);
                if (f.isFile()) return f;
                // 3. Subpasta da data
                for (String sub : subpastasData) {
                    f = new File(new File(base, sub), nomeSimples);
                    if (f.isFile()) return f;
                }
            }
            // 4. Busca pelo nome (ano/mês/dia = até 4 níveis)
            File achado = buscarPorNome(base, nomes);
            if (achado != null) return achado;
        }

        log("Arquivo físico não localizado para ARQUIVO=" + arquivo + " | IDENTIFICACAOARQUIVO=" + identificacao
                + " | bases=" + bases);
        return null;
    }

    private File buscarPorNome(File base, List<String> nomes) {
        Set<String> alvo = new HashSet<>();
        for (String n : nomes) alvo.add(new File(n).getName());
        try (java.util.stream.Stream<java.nio.file.Path> s = Files.walk(base.toPath(), 4)) {
            return s.filter(Files::isRegularFile)
                    .filter(p -> alvo.contains(p.getFileName().toString()))
                    .map(java.nio.file.Path::toFile)
                    .max((a, b) -> Long.compare(a.lastModified(), b.lastModified()))
                    .orElse(null);
        } catch (Exception e) {
            log("Falha na busca em " + base.getPath() + ": " + e.getMessage());
            return null;
        }
    }

    private byte[] lerArquivoDisco(String caminho) {
        if (caminho == null || caminho.trim().isEmpty()) return null;
        File f = new File(caminho.trim());
        if (!f.isFile()) {
            System.out.println("[AnexoNotaService] Arquivo físico não encontrado, ignorado: " + f.getPath());
            return null;
        }
        try {
            return Files.readAllBytes(f.toPath());
        } catch (Exception e) {
            System.out.println("[AnexoNotaService] Falha ao ler " + f.getPath() + ": " + e.getMessage());
            return null;
        }
    }

    private String nomeArquivo(String preferido, String caminhoAlternativo) {
        if (preferido != null && !preferido.trim().isEmpty()) return preferido.trim();
        if (caminhoAlternativo != null && !caminhoAlternativo.trim().isEmpty())
            return new File(caminhoAlternativo.trim()).getName();
        return "anexo";
    }

    private String mimePorTipoConteudo(String tipoConteudo, String nome) {
        // A extensão do nome é mais precisa (TIPOCONTEUDO 'I' sempre vira image/jpeg)
        String porNome = URLConnection.guessContentTypeFromName(nome);
        if (porNome != null) return porNome;
        if ("P".equals(tipoConteudo)) return "application/pdf";
        if ("I".equals(tipoConteudo)) return "image/jpeg";
        if ("X".equals(tipoConteudo)) return "application/vnd.ms-excel";
        return mimePorNome(nome);
    }

    private String mimePorNome(String nome) {
        String mime = URLConnection.guessContentTypeFromName(nome);
        return mime != null ? mime : "application/octet-stream";
    }

    private String chave(String nome, int tamanho) {
        return (nome == null ? "" : nome.toLowerCase()) + "|" + tamanho;
    }

    private String placeholders(int qtd) {
        return placeholders("INST", qtd);
    }

    private String placeholders(String prefixo, int qtd) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < qtd; i++) sb.append(i == 0 ? "" : ", ").append(":").append(prefixo).append(i);
        return sb.toString();
    }
}