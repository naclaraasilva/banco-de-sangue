package app;

import com.sun.net.httpserver.HttpServer;
import io.prometheus.client.CollectorRegistry;
import io.prometheus.client.Counter;
import io.prometheus.client.Gauge;
import io.prometheus.client.Histogram;
import io.prometheus.client.exporter.common.TextFormat;
import io.prometheus.client.hotspot.DefaultExports;

import java.io.OutputStream;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.concurrent.Executors;

public class Main {

    static final Counter REQS = Counter.build()
            .name("http_requests_total").help("Total de requisicoes")
            .labelNames("path", "status").register();
    static final Histogram LAT = Histogram.build()
            .name("http_request_duration_seconds").help("Latencia das requisicoes")
            .labelNames("path").register();
    static final Gauge ESTOQUE = Gauge.build()
            .name("estoque_unidades").help("Unidades de sangue em estoque")
            .labelNames("grupo").register();
    static final Gauge DOADORES = Gauge.build()
            .name("doadores_total").help("Total de doadores cadastrados").register();

    interface Handler { String run() throws Exception; }

    static String env(String k, String d) {
        String v = System.getenv(k);
        return (v == null || v.isEmpty()) ? d : v;
    }

    static Connection con() throws SQLException {
        String url = "jdbc:mysql://" + env("DB_HOST", "localhost") + ":" + env("DB_PORT", "3306")
                + "/" + env("DB_NAME", "banco_sangue") + "?serverTimezone=UTC";
        return DriverManager.getConnection(url, env("DB_USER", "root"), env("DB_PASSWORD", ""));
    }

    static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }

    static String json(ResultSet rs) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        while (rs.next()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("{");
            for (int i = 1; i <= md.getColumnCount(); i++) {
                if (i > 1) sb.append(",");
                String v = rs.getString(i);
                sb.append("\"").append(esc(md.getColumnLabel(i))).append("\":");
                sb.append(v == null ? "null" : "\"" + esc(v) + "\"");
            }
            sb.append("}");
        }
        return sb.append("]").toString();
    }

    static String consulta(String sql) throws Exception {
        try (Connection c = con(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return json(rs);
        }
    }

    static void route(HttpServer server, String path, String contentType, Handler h) {
        server.createContext(path, ex -> {
            Histogram.Timer timer = LAT.labels(path).startTimer();
            int status = 200;
            byte[] body;
            try {
                body = h.run().getBytes(StandardCharsets.UTF_8);
            } catch (Exception e) {
                status = 500;
                body = ("{\"erro\":\"" + esc(String.valueOf(e.getMessage())) + "\"}")
                        .getBytes(StandardCharsets.UTF_8);
                e.printStackTrace();
            }
            ex.getResponseHeaders().set("Content-Type", contentType);
            ex.sendResponseHeaders(status, body.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(body);
            }
            timer.observeDuration();
            REQS.labels(path, String.valueOf(status)).inc();
        });
    }

    static String metricas() throws Exception {
        try (Connection c = con(); Statement st = c.createStatement()) {
            ResultSet rs = st.executeQuery("select grupoSanguineo, unidades from estoque");
            while (rs.next()) ESTOQUE.labels(rs.getString(1)).set(rs.getInt(2));
            ResultSet rs2 = st.executeQuery("select count(*) from doador");
            if (rs2.next()) DOADORES.set(rs2.getInt(1));
        } catch (Exception e) {
            System.err.println("Metricas de negocio indisponiveis: " + e.getMessage());
        }
        StringWriter w = new StringWriter();
        TextFormat.write004(w, CollectorRegistry.defaultRegistry.metricFamilySamples());
        return w.toString();
    }

    public static void main(String[] args) throws Exception {
        DefaultExports.initialize();
        int port = Integer.parseInt(env("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        route(server, "/health", "application/json", () -> {
            try (Connection c = con()) {
                if (!c.isValid(2)) throw new Exception("banco indisponivel");
            }
            return "{\"status\":\"ok\"}";
        });
        route(server, "/doadores", "application/json; charset=utf-8",
                () -> consulta("select * from doador"));
        route(server, "/estoque", "application/json; charset=utf-8",
                () -> consulta("select * from estoque"));
        route(server, "/metrics", TextFormat.CONTENT_TYPE_004, Main::metricas);

        server.start();
        System.out.println("API rodando na porta " + port);
    }
}