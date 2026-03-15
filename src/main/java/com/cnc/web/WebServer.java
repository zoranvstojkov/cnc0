package com.cnc.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.cnc.data.SampleData;
import com.cnc.engine.ExecutionEngine;
import com.cnc.model.*;

import com.sun.net.httpserver.Authenticator;
import com.sun.net.httpserver.BasicAuthenticator;
import com.sun.net.httpserver.HttpContext;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WebServer {

    private final HttpServer server;
    private final Authenticator authenticator;
    private volatile ExecutionEngine engine;

    public WebServer(int port, String username, String password) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        authenticator = new BasicAuthenticator("CNC Controller") {
            @Override
            public boolean checkCredentials(String user, String pwd) {
                return username.equals(user) && password.equals(pwd);
            }
        };
        addContext("/", this::serveStatic);
        addContext("/api/configurations", this::handleConfigurations);
        addContext("/api/workflows", this::handleWorkflows);
        addContext("/api/run/start", this::handleStart);
        addContext("/api/run/pause", this::handlePause);
        addContext("/api/run/resume", this::handleResume);
        addContext("/api/run/stop", this::handleStop);
        addContext("/api/run/status", this::handleStatus);
        addContext("/api/restart", this::handleRestart);
    }

    private void addContext(String path, com.sun.net.httpserver.HttpHandler handler) {
        HttpContext ctx = server.createContext(path, handler);
        ctx.setAuthenticator(authenticator);
    }

    public void start() {
        server.start();
    }

    private void serveStatic(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";

        try (InputStream is = getClass().getResourceAsStream("/static" + path)) {
            if (is == null) {
                sendResponse(exchange, 404, "text/plain", "Not found");
                return;
            }
            byte[] bytes = is.readAllBytes();
            String contentType = path.endsWith(".html") ? "text/html"
                    : path.endsWith(".css") ? "text/css"
                    : path.endsWith(".js") ? "application/javascript"
                    : "application/octet-stream";
            exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private void handleConfigurations(HttpExchange exchange) throws IOException {
        sendResponse(exchange, 200, "application/json", configurationsJson());
    }

    private void handleWorkflows(HttpExchange exchange) throws IOException {
        sendResponse(exchange, 200, "application/json", workflowsJson());
    }

    private void handleStart(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
        int configId = Integer.parseInt(params.getOrDefault("configId", "0"));
        int workflowId = Integer.parseInt(params.getOrDefault("workflowId", "0"));

        Configuration config = SampleData.getConfigurations().stream()
                .filter(c -> c.getId() == configId).findFirst().orElse(null);
        Workflow workflow = SampleData.getWorkflows().stream()
                .filter(w -> w.getId() == workflowId).findFirst().orElse(null);

        if (config == null || workflow == null) {
            sendResponse(exchange, 400, "application/json", "{\"error\":\"Invalid config or workflow id\"}");
            return;
        }

        if (engine != null) engine.stop();
        engine = new ExecutionEngine(config, workflow);
        engine.start();
        sendResponse(exchange, 200, "application/json", "{\"status\":\"started\"}");
    }

    private void handlePause(HttpExchange exchange) throws IOException {
        if (engine != null) engine.pause();
        sendResponse(exchange, 200, "application/json", "{\"status\":\"paused\"}");
    }

    private void handleResume(HttpExchange exchange) throws IOException {
        if (engine != null) engine.resume();
        sendResponse(exchange, 200, "application/json", "{\"status\":\"resumed\"}");
    }

    private void handleStop(HttpExchange exchange) throws IOException {
        if (engine != null) engine.stop();
        sendResponse(exchange, 200, "application/json", "{\"status\":\"stopped\"}");
    }

    private void handleRestart(HttpExchange exchange) throws IOException {
        sendResponse(exchange, 200, "application/json", "{\"status\":\"restarting\"}");
        System.out.println("Restart requested from GUI");
        new Thread(() -> {
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            System.exit(0);
        }).start();
    }

    private void handleStatus(HttpExchange exchange) throws IOException {
        if (engine == null) {
            sendResponse(exchange, 200, "application/json",
                    "{\"state\":\"IDLE\",\"stepIndex\":0,\"stepProgress\":0,\"totalSteps\":0,\"currentStep\":\"\",\"positions\":{}}");
            return;
        }
        var w = engine.getWorkflow();
        int idx = engine.getCurrentStepIndex();
        String currentStep = idx < w.getSteps().size() ? w.getSteps().get(idx).getName() : "";
        Map<String, Double> pos = engine.getPositions();

        StringBuilder sb = new StringBuilder("{");
        sb.append("\"state\":\"").append(engine.getState()).append("\"");
        sb.append(",\"stepIndex\":").append(idx);
        sb.append(",\"stepProgress\":").append(String.format("%.2f", engine.getStepProgress()));
        sb.append(",\"totalSteps\":").append(w.getSteps().size());
        sb.append(",\"currentStep\":\"").append(currentStep).append("\"");
        sb.append(",\"configName\":\"").append(engine.getConfiguration().getName()).append("\"");
        sb.append(",\"workflowName\":\"").append(w.getName()).append("\"");
        sb.append(",\"positions\":{");
        int i = 0;
        for (var entry : pos.entrySet()) {
            if (i++ > 0) sb.append(",");
            sb.append("\"").append(entry.getKey()).append("\":").append(String.format("%.2f", entry.getValue()));
        }
        sb.append("}}");
        sendResponse(exchange, 200, "application/json", sb.toString());
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null) return params;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                params.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                           URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
            }
        }
        return params;
    }

    private String configurationsJson() {
        return toJsonList(SampleData.getConfigurations());
    }

    private String workflowsJson() {
        return toJsonList(SampleData.getWorkflows());
    }

    private String toJsonList(List<?> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            Object item = items.get(i);
            if (item instanceof Configuration c) {
                sb.append("{\"id\":").append(c.getId())
                  .append(",\"name\":\"").append(c.getName()).append("\"")
                  .append(",\"axes\":[");
                for (int j = 0; j < c.getAxes().size(); j++) {
                    if (j > 0) sb.append(",");
                    Axis a = c.getAxes().get(j);
                    sb.append("{\"id\":").append(a.getId())
                      .append(",\"name\":\"").append(a.getName()).append("\"}");
                }
                sb.append("]}");
            } else if (item instanceof Workflow w) {
                sb.append("{\"id\":").append(w.getId())
                  .append(",\"name\":\"").append(w.getName()).append("\"")
                  .append(",\"steps\":[");
                for (int j = 0; j < w.getSteps().size(); j++) {
                    if (j > 0) sb.append(",");
                    Step s = w.getSteps().get(j);
                    sb.append("{\"id\":").append(s.getId())
                      .append(",\"name\":\"").append(s.getName()).append("\"")
                      .append(",\"axis\":\"").append(s.getAxis().getName()).append("\"")
                      .append(",\"function\":\"").append(s.getFunction().getName()).append("\"}");
                }
                sb.append("]}");
            }
        }
        sb.append("]");
        return sb.toString();
    }

    private void sendResponse(HttpExchange exchange, int code, String contentType, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
