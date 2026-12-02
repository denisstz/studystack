package studystack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Servidor HTTP (somente JDK) que expõe o StudyStack como API REST
 * e serve o front-end da pasta "web".
 */
public class Servidor {
    private static final long LIMITE_UPLOAD = 20L * 1024 * 1024;

    private static final class NaoEncontrado extends RuntimeException {
        private static final long serialVersionUID = 1L;

        NaoEncontrado(String mensagem) {
            super(mensagem);
        }
    }

    private final StudyStack app = new StudyStack();
    private final Path web;
    private final Path uploads;

    private Servidor(Path web, Path uploads) {
        this.web = web;
        this.uploads = uploads;
    }

    public static void main(String[] args) throws IOException {
        int porta = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Path web = Paths.get("web").toAbsolutePath().normalize();
        if (!Files.isDirectory(web)) {
            System.err.println("Pasta 'web' não encontrada em: " + web);
            System.err.println("Execute o programa a partir da pasta raiz do projeto (a que contém 'src' e 'web').");
            System.exit(1);
        }
        Servidor s = new Servidor(web, Paths.get("uploads").toAbsolutePath().normalize());
        s.dadosExemplo();
        s.iniciar(porta);
    }

    private void iniciar(int porta) throws IOException {
        HttpServer srv;
        try {
            srv = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), porta), 0);
        } catch (BindException e) {
            System.err.println("A porta " + porta + " já está em uso. Feche o outro programa ou use outra porta:");
            System.err.println("  java -cp out studystack.Servidor 9090");
            return;
        }
        srv.createContext("/api", this::api);
        srv.createContext("/", this::estatico);
        srv.start();
        System.out.println("StudyStack rodando em http://localhost:" + porta + "  (Ctrl+C para parar)");
    }

    private void dadosExemplo() {
        Materia poo = new Materia("Programação Orientada a Objetos");
        Materia bd = new Materia("Banco de Dados");
        app.adicionarMateria(poo);
        app.adicionarMateria(bd);

        Tarefa t1 = new Tarefa("Fazer diagrama de classes", Prioridade.ALTA);
        Tarefa t2 = new Tarefa("Implementar em Java", Prioridade.MEDIA);
        Tarefa t3 = new Tarefa("Lista de exercícios SQL", Prioridade.BAIXA);
        poo.adicionarTarefa(t1);
        poo.adicionarTarefa(t2);
        bd.adicionarTarefa(t3);
        app.moverTarefa(t1, Status.EM_ANDAMENTO);
        app.moverTarefa(t3, Status.CONCLUIDA);

        poo.adicionarAvaliacao(new Avaliacao("P1 de POO", TipoAvaliacao.PROVA_INTERMEDIARIA, diaDaqui(9)));
        bd.adicionarAvaliacao(new Avaliacao("Projeto final de BD", TipoAvaliacao.ENVIO_PROJETO, diaDaqui(4)));
    }

    // ------------------------------------------------------------------ API

    private void api(HttpExchange ex) throws IOException {
        try {
            String[] p = partes(ex.getRequestURI().getPath());
            String m = ex.getRequestMethod();
            Object resposta;
            synchronized (this) {
                if (m.equals("GET") && p.length == 4 && p[1].equals("anexos") && p[3].equals("arquivo")) {
                    baixar(ex, p[2]);
                    return;
                }
                resposta = rotear(ex, m, p);
            }
            json(ex, 200, resposta);
        } catch (NaoEncontrado e) {
            json(ex, 404, erro(e.getMessage()));
        } catch (IllegalArgumentException | NullPointerException | DateTimeException e) {
            json(ex, 400, erro(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            json(ex, 500, erro("Erro interno do servidor"));
        }
    }

    private Object rotear(HttpExchange ex, String m, String[] p) throws IOException {
        int n = p.length;
        String r = n > 1 ? p[1] : "";
        boolean get = m.equals("GET");
        boolean post = m.equals("POST");
        boolean put = m.equals("PUT");
        boolean del = m.equals("DELETE");

        if (get && r.equals("estado") && n == 2) {
            return estado();
        }

        if (r.equals("materias")) {
            if (post && n == 2) {
                app.adicionarMateria(new Materia(texto(corpo(ex), "nome")));
                return estado();
            }
            if (del && n == 3) {
                Materia mat = materia(p[2]);
                for (Tarefa t : mat.listarTarefas()) {
                    apagarArquivos(t);
                }
                app.removerMateria(mat);
                return estado();
            }
            if (post && n == 4 && p[3].equals("tarefas")) {
                Map<String, Object> c = corpo(ex);
                Materia mat = materia(p[2]);
                Prioridade pr = c.get("prioridade") == null
                        ? Prioridade.MEDIA : Prioridade.valueOf(texto(c, "prioridade"));
                mat.adicionarTarefa(new Tarefa(texto(c, "nome"), pr));
                return estado();
            }
            if (post && n == 4 && p[3].equals("avaliacoes")) {
                Map<String, Object> c = corpo(ex);
                Materia mat = materia(p[2]);
                mat.adicionarAvaliacao(new Avaliacao(texto(c, "nome"),
                        TipoAvaliacao.valueOf(texto(c, "tipo")), textoParaData(texto(c, "data"))));
                return estado();
            }
        }

        if (r.equals("tarefas") && n >= 3) {
            Tarefa t = tarefa(p[2]);
            if (del && n == 3) {
                apagarArquivos(t);
                materiaDaTarefa(t).removerTarefa(t);
                return estado();
            }
            if (post && n == 4) {
                Map<String, Object> c = corpo(ex);
                switch (p[3]) {
                    case "mover":
                        app.moverTarefa(t, Status.valueOf(texto(c, "status")));
                        return estado();
                    case "prioridade":
                        t.mudarPrioridade(Prioridade.valueOf(texto(c, "prioridade")));
                        return estado();
                    case "comentarios":
                        t.adicionarComentario(new Comentario(texto(c, "texto")));
                        return estado();
                    default:
                        break;
                }
            }
        }

        if (r.equals("comentarios") && n >= 3) {
            Comentario co = comentario(p[2]);
            if (put && n == 3) {
                co.editarTexto(texto(corpo(ex), "texto"));
                return estado();
            }
            if (del && n == 3) {
                for (Anexo a : co.listarAnexos()) {
                    apagarArquivo(a);
                }
                tarefaDoComentario(co).removerComentario(co);
                return estado();
            }
            if (post && n == 4 && p[3].equals("anexos")) {
                upload(ex, co);
                return estado();
            }
        }

        if (r.equals("anexos") && del && n == 3) {
            Anexo a = anexo(p[2]);
            comentarioDoAnexo(a).removerAnexo(a);
            apagarArquivo(a);
            return estado();
        }

        if (r.equals("avaliacoes")) {
            if (get && n == 2) {
                return listarAvaliacoes(ex);
            }
            if (n == 3) {
                Avaliacao a = avaliacao(p[2]);
                if (del) {
                    a.getMateria().removerAvaliacao(a);
                    return estado();
                }
                if (put) {
                    Map<String, Object> c = corpo(ex);
                    if (c.containsKey("tipo")) {
                        a.alterarTipo(TipoAvaliacao.valueOf(texto(c, "tipo")));
                    }
                    if (c.containsKey("data")) {
                        a.alterarData(textoParaData(texto(c, "data")));
                    }
                    return estado();
                }
            }
        }

        if (r.equals("visualizacao") && post && n == 2) {
            app.mudarVisualizacao(Visualizacao.valueOf(texto(corpo(ex), "visualizacao")));
            return estado();
        }

        throw new NaoEncontrado("Rota não encontrada: " + m + " /" + String.join("/", p));
    }

    /** GET /api/avaliacoes?q=&tipo=&data= usa os métodos de consulta do StudyStack. */
    private List<Object> listarAvaliacoes(HttpExchange ex) {
        Map<String, String> q = consulta(ex.getRequestURI().getRawQuery());
        List<Avaliacao> lista = new ArrayList<>(app.ordenarAvaliacoesPorData());
        String tipo = q.getOrDefault("tipo", "");
        String data = q.getOrDefault("data", "");
        String busca = q.getOrDefault("q", "");
        if (!tipo.isEmpty()) {
            lista.retainAll(app.filtrarAvaliacoesPorTipo(TipoAvaliacao.valueOf(tipo)));
        }
        if (!data.isEmpty()) {
            lista.retainAll(app.listarAvaliacoesPorData(textoParaData(data)));
        }
        if (!busca.trim().isEmpty()) {
            lista.retainAll(app.buscarAvaliacao(busca));
        }
        List<Object> saida = new ArrayList<>();
        for (Avaliacao a : lista) {
            saida.add(avaliacaoMap(a));
        }
        return saida;
    }

    // ------------------------------------------------------- serialização

    private Map<String, Object> estado() {
        Map<String, Object> e = new LinkedHashMap<>();
        List<Object> ms = new ArrayList<>();
        for (Materia m : app.getMaterias()) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("id", m.getId());
            mm.put("nome", m.getNome());
            List<Object> ts = new ArrayList<>();
            for (Tarefa t : m.listarTarefas()) {
                ts.add(tarefaMap(t));
            }
            mm.put("tarefas", ts);
            List<Object> as = new ArrayList<>();
            for (Avaliacao a : m.listarAvaliacoes()) {
                as.add(avaliacaoMap(a));
            }
            mm.put("avaliacoes", as);
            ms.add(mm);
        }
        e.put("materias", ms);

        List<Object> cols = new ArrayList<>();
        for (Coluna c : app.getColunas()) {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("status", c.getStatus().name());
            List<Object> ids = new ArrayList<>();
            for (Tarefa t : c.listarTarefas()) {
                ids.add(t.getId());
            }
            cm.put("tarefas", ids);
            cols.add(cm);
        }
        e.put("colunas", cols);
        e.put("visualizacao", app.getVisualizacaoAtual().name());
        return e;
    }

    private Map<String, Object> tarefaMap(Tarefa t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("nome", t.getNome());
        m.put("status", t.getStatus().name());
        m.put("prioridade", t.getPrioridade().name());
        List<Object> cs = new ArrayList<>();
        for (Comentario c : t.listarComentarios()) {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("id", c.getId());
            cm.put("texto", c.getTexto());
            cm.put("data", dataParaTexto(c.getData()));
            List<Object> as = new ArrayList<>();
            for (Anexo a : c.listarAnexos()) {
                Map<String, Object> am = new LinkedHashMap<>();
                am.put("id", a.getId());
                am.put("nome", a.getNomeArquivo());
                am.put("tipo", a.getTipo().name());
                am.put("tamanho", a.getTamanhoBytes());
                as.add(am);
            }
            cm.put("anexos", as);
            cs.add(cm);
        }
        m.put("comentarios", cs);
        return m;
    }

    private Map<String, Object> avaliacaoMap(Avaliacao a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("nome", a.getNome());
        m.put("tipo", a.getTipo().name());
        m.put("data", dataParaTexto(a.getData()));
        m.put("materiaId", a.getMateria().getId());
        m.put("materiaNome", a.getMateria().getNome());
        return m;
    }

    // ------------------------------------------------------------ buscas

    private Materia materia(String id) {
        for (Materia m : app.getMaterias()) {
            if (m.getId().equals(id)) {
                return m;
            }
        }
        throw new NaoEncontrado("Matéria não encontrada");
    }

    private Tarefa tarefa(String id) {
        for (Materia m : app.getMaterias()) {
            for (Tarefa t : m.listarTarefas()) {
                if (t.getId().equals(id)) {
                    return t;
                }
            }
        }
        throw new NaoEncontrado("Tarefa não encontrada");
    }

    private Materia materiaDaTarefa(Tarefa t) {
        for (Materia m : app.getMaterias()) {
            if (m.listarTarefas().contains(t)) {
                return m;
            }
        }
        throw new NaoEncontrado("Matéria da tarefa não encontrada");
    }

    private Comentario comentario(String id) {
        for (Materia m : app.getMaterias()) {
            for (Tarefa t : m.listarTarefas()) {
                for (Comentario c : t.listarComentarios()) {
                    if (c.getId().equals(id)) {
                        return c;
                    }
                }
            }
        }
        throw new NaoEncontrado("Comentário não encontrado");
    }

    private Tarefa tarefaDoComentario(Comentario alvo) {
        for (Materia m : app.getMaterias()) {
            for (Tarefa t : m.listarTarefas()) {
                if (t.listarComentarios().contains(alvo)) {
                    return t;
                }
            }
        }
        throw new NaoEncontrado("Tarefa do comentário não encontrada");
    }

    private Anexo anexo(String id) {
        for (Materia m : app.getMaterias()) {
            for (Tarefa t : m.listarTarefas()) {
                for (Comentario c : t.listarComentarios()) {
                    for (Anexo a : c.listarAnexos()) {
                        if (a.getId().equals(id)) {
                            return a;
                        }
                    }
                }
            }
        }
        throw new NaoEncontrado("Anexo não encontrado");
    }

    private Comentario comentarioDoAnexo(Anexo alvo) {
        for (Materia m : app.getMaterias()) {
            for (Tarefa t : m.listarTarefas()) {
                for (Comentario c : t.listarComentarios()) {
                    if (c.listarAnexos().contains(alvo)) {
                        return c;
                    }
                }
            }
        }
        throw new NaoEncontrado("Comentário do anexo não encontrado");
    }

    private Avaliacao avaliacao(String id) {
        for (Materia m : app.getMaterias()) {
            for (Avaliacao a : m.listarAvaliacoes()) {
                if (a.getId().equals(id)) {
                    return a;
                }
            }
        }
        throw new NaoEncontrado("Avaliação não encontrada");
    }

    // ----------------------------------------------------------- anexos

    /** Recebe os bytes do arquivo, grava em uploads/ e usa Comentario.adicionarAnexo(Path). */
    private void upload(HttpExchange ex, Comentario c) throws IOException {
        String cab = ex.getRequestHeaders().getFirst("X-Nome-Arquivo");
        if (cab == null || cab.trim().isEmpty()) {
            throw new IllegalArgumentException("Cabeçalho X-Nome-Arquivo ausente");
        }
        String nome = URLDecoder.decode(cab, StandardCharsets.UTF_8)
                .replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        if (nome.isEmpty() || nome.equals(".") || nome.equals("..")) {
            nome = "arquivo";
        }
        byte[] dados = ex.getRequestBody().readNBytes((int) LIMITE_UPLOAD + 1);
        if (dados.length > LIMITE_UPLOAD) {
            throw new IllegalArgumentException("Arquivo maior que 20 MB");
        }
        Path dir = uploads.resolve(UUID.randomUUID().toString());
        Files.createDirectories(dir);
        Path arq;
        try {
            arq = dir.resolve(nome);
        } catch (InvalidPathException e) {
            // sistema de arquivos que não aceita certos caracteres: usa só ASCII
            arq = dir.resolve(nome.replaceAll("[^\\x20-\\x7E]", "_"));
        }
        Files.write(arq, dados);
        try {
            c.adicionarAnexo(arq);
        } catch (RuntimeException e) {
            Files.deleteIfExists(arq);
            Files.deleteIfExists(dir);
            throw e;
        }
    }

    private void baixar(HttpExchange ex, String id) throws IOException {
        Anexo a = anexo(id);
        Path f = Paths.get(a.getCaminho());
        if (!Files.isRegularFile(f)) {
            throw new NaoEncontrado("Arquivo não encontrado no disco");
        }
        ex.getResponseHeaders().set("Content-Type", "application/octet-stream");
        ex.getResponseHeaders().set("Content-Disposition", "attachment; filename*=UTF-8''"
                + URLEncoder.encode(a.getNomeArquivo(), StandardCharsets.UTF_8).replace("+", "%20"));
        enviar(ex, 200, Files.readAllBytes(f));
    }

    private void apagarArquivos(Tarefa t) {
        for (Comentario c : t.listarComentarios()) {
            for (Anexo a : c.listarAnexos()) {
                apagarArquivo(a);
            }
        }
    }

    private void apagarArquivo(Anexo a) {
        try {
            Path f = Paths.get(a.getCaminho());
            Files.deleteIfExists(f);
            Path dir = f.getParent();
            if (dir != null && uploads.equals(dir.getParent())) {
                Files.deleteIfExists(dir);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Não foi possível apagar o arquivo: " + a.getCaminho());
        }
    }

    // -------------------------------------------------- arquivos estáticos

    private void estatico(HttpExchange ex) throws IOException {
        Path arq = null;
        try {
            if (ex.getRequestMethod().equals("GET")) {
                String caminho = URLDecoder.decode(ex.getRequestURI().getPath(), StandardCharsets.UTF_8);
                if (caminho.equals("/")) {
                    caminho = "/index.html";
                }
                arq = web.resolve(caminho.substring(1)).normalize();
            }
        } catch (RuntimeException e) {
            arq = null;
        }
        if (arq == null || !arq.startsWith(web) || !Files.isRegularFile(arq)) {
            ex.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            enviar(ex, 404, "Não encontrado".getBytes(StandardCharsets.UTF_8));
            return;
        }
        ex.getResponseHeaders().set("Content-Type", tipoConteudo(arq.getFileName().toString()));
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        enviar(ex, 200, Files.readAllBytes(arq));
    }

    private static String tipoConteudo(String nome) {
        String n = nome.toLowerCase();
        if (n.endsWith(".html")) return "text/html; charset=utf-8";
        if (n.endsWith(".css")) return "text/css; charset=utf-8";
        if (n.endsWith(".js")) return "text/javascript; charset=utf-8";
        if (n.endsWith(".json")) return "application/json; charset=utf-8";
        if (n.endsWith(".svg")) return "image/svg+xml";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }

    // ------------------------------------------------------------ utilitários

    private static void json(HttpExchange ex, int codigo, Object corpo) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        enviar(ex, codigo, Json.escrever(corpo).getBytes(StandardCharsets.UTF_8));
    }

    private static void enviar(HttpExchange ex, int codigo, byte[] bytes) throws IOException {
        ex.sendResponseHeaders(codigo, bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            if (bytes.length > 0) {
                os.write(bytes);
            }
        }
    }

    private static Map<String, Object> erro(String mensagem) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("erro", mensagem == null ? "Requisição inválida" : mensagem);
        return m;
    }

    private static String[] partes(String caminho) {
        return Arrays.stream(caminho.split("/")).filter(x -> !x.isEmpty()).toArray(String[]::new);
    }

    private static Map<String, String> consulta(String bruto) {
        Map<String, String> m = new HashMap<>();
        if (bruto == null) {
            return m;
        }
        for (String par : bruto.split("&")) {
            if (par.isEmpty()) {
                continue;
            }
            int i = par.indexOf('=');
            String k = i < 0 ? par : par.substring(0, i);
            String v = i < 0 ? "" : par.substring(i + 1);
            m.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
        }
        return m;
    }

    private static Map<String, Object> corpo(HttpExchange ex) throws IOException {
        String t = new String(ex.getRequestBody().readNBytes(1_000_000), StandardCharsets.UTF_8).trim();
        Map<String, Object> vazio = new HashMap<>();
        if (t.isEmpty()) {
            return vazio;
        }
        Object o = Json.ler(t);
        if (!(o instanceof Map)) {
            throw new IllegalArgumentException("O corpo deve ser um objeto JSON");
        }
        Map<String, Object> saida = new HashMap<>();
        for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
            saida.put(String.valueOf(e.getKey()), e.getValue());
        }
        return saida;
    }

    private static String texto(Map<String, Object> c, String campo) {
        Object v = c.get(campo);
        if (!(v instanceof String) || ((String) v).trim().isEmpty()) {
            throw new IllegalArgumentException("Campo obrigatório: " + campo);
        }
        return ((String) v).trim();
    }

    private static String dataParaTexto(Date d) {
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().toString();
    }

    private static Date textoParaData(String s) {
        return Date.from(LocalDate.parse(s).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant());
    }

    private static Date diaDaqui(int dias) {
        return Date.from(LocalDate.now().plusDays(dias).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant());
    }
}
