package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Aplicação Web do projeto (MPV).
 * Servidor HTTP do próprio Java (com.sun.net.httpserver) + JDBC/MySQL.
 * Não precisa de Tomcat, Spring nem Maven: basta o JDK e o driver MySQL Connector/J.
 *
 * Rotas:
 *   GET    /api/status                      -> situação da conexão
 *   GET    /api/amostras                    -> lista todas as amostras
 *   POST   /api/amostras                    -> insere (formulário)
 *   PUT    /api/amostras/{id}               -> altera (formulário)
 *   DELETE /api/amostras/{id}               -> exclui
 *   GET    /api/estatisticas                -> estatística descritiva de todas as variáveis
 *   GET    /api/regressao?x=coluna&y=coluna -> regressão linear simples
 *   /qualquer-outro-caminho                 -> arquivos da pasta public/ (site)
 */
public class Servidor {

    private static Db db;
    private static File pastaPublica;

    public static void main(String[] args) throws Exception {
        String config = args.length > 0 ? args[0] : "config.properties";
        Properties p = new Properties();
        FileInputStream in = new FileInputStream(config);
        try { p.load(in); } finally { in.close(); }
        int porta = Integer.parseInt(p.getProperty("servidor.porta", "8080"));
        pastaPublica = new File(p.getProperty("servidor.pasta", "public"));

        db = new Db(config);

        HttpServer server = HttpServer.create(new InetSocketAddress(porta), 0);
        server.createContext("/api/", new ApiHandler());
        server.createContext("/", new ArquivosHandler());
        server.start();
        System.out.println("=====================================================");
        System.out.println(" Servidor iniciado! Abra no navegador:");
        System.out.println("   http://localhost:" + porta);
        System.out.println(" (para parar, feche esta janela ou clique no quadrado vermelho do NetBeans)");
        System.out.println("=====================================================");
    }

    // ===================================================== API
    static class ApiHandler implements HttpHandler {
        public void handle(HttpExchange ex) {
            try {
                String caminho = ex.getRequestURI().getPath();
                String metodo = ex.getRequestMethod();
                Map<String, String> q = parametros(ex.getRequestURI().getRawQuery());

                if (caminho.equals("/api/status")) {
                    int total = db.contar();
                    responder(ex, 200, new Json().abreObjeto().par("ok", true).par("banco", "conectado")
                            .par("total", total).par("modo", "servidor").fechaObjeto().toString());

                } else if (caminho.equals("/api/amostras") && metodo.equals("GET")) {
                    responder(ex, 200, amostrasJson(db.listar()));

                } else if (caminho.equals("/api/amostras") && metodo.equals("POST")) {
                    Map<String, String> f = parametros(lerCorpo(ex));
                    String cod = obrigatorio(f.get("codigo_amostra"));
                    int id = db.inserir(cod, numeros(f));
                    responder(ex, 201, new Json().abreObjeto().par("ok", true).par("id", id).fechaObjeto().toString());

                } else if (caminho.startsWith("/api/amostras/") && metodo.equals("PUT")) {
                    int id = Integer.parseInt(caminho.substring("/api/amostras/".length()));
                    Map<String, String> f = parametros(lerCorpo(ex));
                    int n = db.atualizar(id, obrigatorio(f.get("codigo_amostra")), numeros(f));
                    responder(ex, n > 0 ? 200 : 404, new Json().abreObjeto().par("ok", n > 0).fechaObjeto().toString());

                } else if (caminho.startsWith("/api/amostras/") && metodo.equals("DELETE")) {
                    int id = Integer.parseInt(caminho.substring("/api/amostras/".length()));
                    int n = db.excluir(id);
                    responder(ex, n > 0 ? 200 : 404, new Json().abreObjeto().par("ok", n > 0).fechaObjeto().toString());

                } else if (caminho.equals("/api/estatisticas")) {
                    responder(ex, 200, estatisticasJson(db.listar()));

                } else if (caminho.equals("/api/regressao")) {
                    String x = coluna(q.get("x")), y = coluna(q.get("y"));
                    responder(ex, 200, regressaoJson(db.listar(), x, y));

                } else {
                    responder(ex, 404, erro("Rota não encontrada: " + metodo + " " + caminho));
                }
            } catch (IllegalArgumentException e) {
                responderSeguro(ex, 400, erro(e.getMessage()));
            } catch (Exception e) {
                responderSeguro(ex, 500, erro("Erro no servidor/banco: " + e.getMessage()));
            }
        }
    }

    // ===================================================== JSON das respostas
    static String amostrasJson(List<Db.Amostra> lista) {
        Json j = new Json().abreLista();
        for (Db.Amostra a : lista) {
            j.abreObjeto().par("id", a.id).par("codigo_amostra", a.codigo);
            for (String col : Db.COLUNAS) {
                BigDecimal v = a.valores.get(col);
                j.par(col, v == null ? null : v.doubleValue());
            }
            j.fechaObjeto();
        }
        return j.fechaLista().toString();
    }

    static double[] vetor(List<Db.Amostra> lista, String col) {
        List<Double> l = new ArrayList<Double>();
        for (Db.Amostra a : lista) if (a.valores.get(col) != null) l.add(a.valores.get(col).doubleValue());
        double[] v = new double[l.size()];
        for (int i = 0; i < v.length; i++) v[i] = l.get(i);
        return v;
    }

    static String estatisticasJson(List<Db.Amostra> lista) {
        Json j = new Json().abreLista();
        for (String col : Db.COLUNAS) {
            double[] v = vetor(lista, col);
            if (v.length < 2) continue;
            String[] r = Db.ROTULOS.get(col);
            j.abreObjeto().par("coluna", col).par("nome", r[0]).par("unidade", r[1]).par("n", v.length)
             .par("media", Estatistica.media(v)).par("mediana", Estatistica.mediana(v))
             .par("minimo", Estatistica.minimo(v)).par("maximo", Estatistica.maximo(v))
             .par("amplitude", Estatistica.amplitude(v)).par("variancia", Estatistica.variancia(v))
             .par("desvio_padrao", Estatistica.desvioPadrao(v)).par("cv", Estatistica.cv(v))
             .par("freq_moda", Estatistica.frequenciaModa(v));
            j.chave("moda").abreLista();
            for (double m : Estatistica.moda(v)) j.valor(m);
            j.fechaLista();
            j.chave("frequencia").abreLista();
            for (Estatistica.Classe c : Estatistica.tabelaFrequencia(v)) {
                j.abreObjeto().par("li", c.li).par("ls", c.ls).par("fi", c.fi).par("fr", c.fr)
                 .par("Fi", c.Fi).par("Fr", c.Fr).fechaObjeto();
            }
            j.fechaLista().fechaObjeto();
        }
        return j.fechaLista().toString();
    }

    static String regressaoJson(List<Db.Amostra> lista, String cx, String cy) {
        List<double[]> pares = new ArrayList<double[]>();
        for (Db.Amostra a : lista) {
            BigDecimal x = a.valores.get(cx), y = a.valores.get(cy);
            if (x != null && y != null) pares.add(new double[] { x.doubleValue(), y.doubleValue() });
        }
        if (pares.size() < 3) throw new IllegalArgumentException("Dados insuficientes para a regressão.");
        double[] x = new double[pares.size()], y = new double[pares.size()];
        for (int i = 0; i < x.length; i++) { x[i] = pares.get(i)[0]; y[i] = pares.get(i)[1]; }
        double a = Estatistica.inclinacao(x, y), b = Estatistica.intercepto(x, y), r = Estatistica.correlacao(x, y);
        Json j = new Json().abreObjeto().par("x", cx).par("y", cy).par("n", x.length)
                .par("a", a).par("b", b).par("r", r).par("r2", r * r).par("forca", Estatistica.forca(r));
        j.chave("pontos").abreLista();
        for (int i = 0; i < x.length; i++) j.abreLista().valor(x[i]).valor(y[i]).fechaLista();
        return j.fechaLista().fechaObjeto().toString();
    }

    static String erro(String msg) {
        return new Json().abreObjeto().par("ok", false).par("erro", msg).fechaObjeto().toString();
    }

    // ===================================================== auxiliares
    static String coluna(String c) {
        for (String col : Db.COLUNAS) if (col.equals(c)) return col;
        throw new IllegalArgumentException("Coluna inválida: " + c);
    }

    static String obrigatorio(String s) {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException("Informe o código da amostra.");
        if (s.trim().length() > 20) throw new IllegalArgumentException("Código com mais de 20 caracteres.");
        return s.trim();
    }

    static Map<String, BigDecimal> numeros(Map<String, String> f) {
        Map<String, BigDecimal> v = new LinkedHashMap<String, BigDecimal>();
        for (String col : Db.COLUNAS) {
            String s = f.get(col);
            if (s == null || s.trim().isEmpty()) { v.put(col, null); continue; }
            try {
                v.put(col, new BigDecimal(s.trim().replace(',', '.')));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Valor inválido em " + Db.ROTULOS.get(col)[0] + ": " + s);
            }
        }
        return v;
    }

    static Map<String, String> parametros(String raw) {
        Map<String, String> m = new HashMap<String, String>();
        if (raw == null || raw.isEmpty()) return m;
        for (String par : raw.split("&")) {
            int i = par.indexOf('=');
            try {
                String k = URLDecoder.decode(i < 0 ? par : par.substring(0, i), "UTF-8");
                String v = i < 0 ? "" : URLDecoder.decode(par.substring(i + 1), "UTF-8");
                m.put(k, v);
            } catch (Exception e) { /* ignora parâmetro malformado */ }
        }
        return m;
    }

    static String lerCorpo(HttpExchange ex) throws Exception {
        InputStream in = ex.getRequestBody();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return new String(out.toByteArray(), "UTF-8");
    }

    static void responder(HttpExchange ex, int status, String json) throws Exception {
        byte[] b = json.getBytes("UTF-8");
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, b.length);
        OutputStream os = ex.getResponseBody();
        os.write(b);
        os.close();
    }

    static void responderSeguro(HttpExchange ex, int status, String json) {
        try { responder(ex, status, json); } catch (Exception ignore) { ex.close(); }
    }

    // ===================================================== arquivos do site
    static class ArquivosHandler implements HttpHandler {
        public void handle(HttpExchange ex) {
            try {
                String caminho = URLDecoder.decode(ex.getRequestURI().getPath(), "UTF-8");
                if (caminho.equals("/")) caminho = "/index.html";
                File f = new File(pastaPublica, caminho).getCanonicalFile();
                // segurança: não deixa sair da pasta public/
                if (!f.getPath().startsWith(pastaPublica.getCanonicalPath()) || !f.isFile()) {
                    byte[] b = "404 - arquivo não encontrado".getBytes("UTF-8");
                    ex.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
                    ex.sendResponseHeaders(404, b.length);
                    ex.getResponseBody().write(b);
                    ex.close();
                    return;
                }
                ex.getResponseHeaders().set("Content-Type", tipo(f.getName()));
                ex.sendResponseHeaders(200, f.length());
                OutputStream os = ex.getResponseBody();
                FileInputStream in = new FileInputStream(f);
                try {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                } finally {
                    in.close();
                    os.close();
                }
            } catch (Exception e) {
                ex.close();
            }
        }
    }

    static String tipo(String nome) {
        String n = nome.toLowerCase();
        if (n.endsWith(".html")) return "text/html; charset=UTF-8";
        if (n.endsWith(".css")) return "text/css; charset=UTF-8";
        if (n.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (n.endsWith(".json")) return "application/json; charset=UTF-8";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }
}
