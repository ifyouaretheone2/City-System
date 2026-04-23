import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    private static final int DEFAULT_PORT = 8080;
    private static final String STATIC_FILE = "web/index.html";
    private static final List<Project> PROJECTS = new ArrayList<>();
    private static final AtomicInteger ID_SEQ = new AtomicInteger(1001);

    public static void main(String[] args) throws IOException {
        seedData();
        HttpServer server = createServerWithFallback(DEFAULT_PORT, 20);
        server.createContext("/", new StaticHandler());
        server.createContext("/api/projects", new ProjectHandler());
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("城市街道项目管理系统已启动: http://localhost:" + server.getAddress().getPort());
    }

    private static HttpServer createServerWithFallback(int startPort, int attempts) throws IOException {
        IOException lastException = null;
        for (int i = 0; i < attempts; i++) {
            int port = startPort + i;
            try {
                return HttpServer.create(new InetSocketAddress(port), 0);
            } catch (IOException ex) {
                lastException = ex;
            }
        }
        throw lastException == null ? new IOException("无法创建HTTP服务器") : lastException;
    }

    private static void seedData() {
        PROJECTS.add(new Project(ID_SEQ.getAndIncrement(), "人民路改造", "一标段人行道与照明提升", "建设中", "高", "2026-04-01", "2026-08-30"));
        PROJECTS.add(new Project(ID_SEQ.getAndIncrement(), "滨河街绿化", "沿街绿化带补植与灌溉升级", "未开始", "中", "2026-05-10", "2026-07-20"));
        PROJECTS.add(new Project(ID_SEQ.getAndIncrement(), "朝阳巷排水修复", "雨季前完成排水节点整治", "延期", "高", "2026-03-15", "2026-06-15"));
    }

    static class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (!"/".equals(path) && !"/index.html".equals(path)) {
                send(exchange, 404, "text/plain; charset=utf-8", "404 Not Found");
                return;
            }
            Path html = Path.of(STATIC_FILE);
            if (!Files.exists(html)) {
                send(exchange, 500, "text/plain; charset=utf-8", "页面文件不存在: " + STATIC_FILE);
                return;
            }
            byte[] body = Files.readAllBytes(html);
            send(exchange, 200, "text/html; charset=utf-8", body);
        }
    }

    static class ProjectHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            String method = exchange.getRequestMethod().toUpperCase();
            String path = exchange.getRequestURI().getPath();

            try {
                if ("/api/projects".equals(path)) {
                    switch (method) {
                        case "GET":
                            listProjects(exchange);
                            return;
                        case "POST":
                            createProject(exchange);
                            return;
                        default:
                            send(exchange, 405, "application/json; charset=utf-8", "{\"message\":\"Method Not Allowed\"}");
                            return;
                    }
                }

                if (path.startsWith("/api/projects/")) {
                    String idText = path.substring("/api/projects/".length());
                    int id = Integer.parseInt(idText);
                    switch (method) {
                        case "PUT":
                            updateProject(exchange, id);
                            return;
                        case "DELETE":
                            deleteProject(exchange, id);
                            return;
                        default:
                            send(exchange, 405, "application/json; charset=utf-8", "{\"message\":\"Method Not Allowed\"}");
                            return;
                    }
                }

                send(exchange, 404, "application/json; charset=utf-8", "{\"message\":\"Not Found\"}");
            } catch (NumberFormatException e) {
                send(exchange, 400, "application/json; charset=utf-8", "{\"message\":\"ID格式错误\"}");
            } catch (Exception e) {
                String message = "{\"message\":\"" + escapeJson(e.getMessage() == null ? "服务器错误" : e.getMessage()) + "\"}";
                send(exchange, 500, "application/json; charset=utf-8", message);
            }
        }

        private void listProjects(HttpExchange exchange) throws IOException {
            List<Project> copy;
            synchronized (PROJECTS) {
                copy = new ArrayList<>(PROJECTS);
            }
            copy.sort(Comparator.comparingInt(p -> p.id));
            String json = "{\"data\":" + toJsonArray(copy) + ",\"count\":" + copy.size() + "}";
            send(exchange, 200, "application/json; charset=utf-8", json);
        }

        private void createProject(HttpExchange exchange) throws IOException {
            String body = readBody(exchange.getRequestBody());
            Map<String, String> map = parseSimpleJson(body);
            String name = required(map, "name");
            String description = map.getOrDefault("description", "");
            String status = normalizeStatus(map.getOrDefault("status", "未开始"));
            String level = normalizeLevel(map.getOrDefault("level", "中"));
            String startDate = normalizeDate(map.getOrDefault("startDate", LocalDate.now().toString()));
            String endDate = normalizeDate(map.getOrDefault("endDate", LocalDate.now().plusMonths(2).toString()));

            Project project = new Project(ID_SEQ.getAndIncrement(), name, description, status, level, startDate, endDate);
            synchronized (PROJECTS) {
                PROJECTS.add(project);
            }
            send(exchange, 201, "application/json; charset=utf-8", "{\"message\":\"创建成功\",\"data\":" + project.toJson() + "}");
        }

        private void updateProject(HttpExchange exchange, int id) throws IOException {
            String body = readBody(exchange.getRequestBody());
            Map<String, String> map = parseSimpleJson(body);
            synchronized (PROJECTS) {
                for (Project p : PROJECTS) {
                    if (p.id == id) {
                        if (map.containsKey("name")) {
                            p.name = required(map, "name");
                        }
                        if (map.containsKey("description")) {
                            p.description = map.get("description");
                        }
                        if (map.containsKey("status")) {
                            p.status = normalizeStatus(map.get("status"));
                        }
                        if (map.containsKey("level")) {
                            p.level = normalizeLevel(map.get("level"));
                        }
                        if (map.containsKey("startDate")) {
                            p.startDate = normalizeDate(map.get("startDate"));
                        }
                        if (map.containsKey("endDate")) {
                            p.endDate = normalizeDate(map.get("endDate"));
                        }
                        send(exchange, 200, "application/json; charset=utf-8", "{\"message\":\"更新成功\",\"data\":" + p.toJson() + "}");
                        return;
                    }
                }
            }
            send(exchange, 404, "application/json; charset=utf-8", "{\"message\":\"项目不存在\"}");
        }

        private void deleteProject(HttpExchange exchange, int id) throws IOException {
            synchronized (PROJECTS) {
                boolean removed = PROJECTS.removeIf(p -> p.id == id);
                if (removed) {
                    send(exchange, 200, "application/json; charset=utf-8", "{\"message\":\"删除成功\"}");
                    return;
                }
            }
            send(exchange, 404, "application/json; charset=utf-8", "{\"message\":\"项目不存在\"}");
        }
    }

    static class Project {
        int id;
        String name;
        String description;
        String status;
        String level;
        String startDate;
        String endDate;

        Project(int id, String name, String description, String status, String level, String startDate, String endDate) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.status = status;
            this.level = level;
            this.startDate = startDate;
            this.endDate = endDate;
        }

        String toJson() {
            return "{"
                    + "\"id\":" + id + ","
                    + "\"name\":\"" + escapeJson(name) + "\","
                    + "\"description\":\"" + escapeJson(description) + "\","
                    + "\"status\":\"" + escapeJson(status) + "\","
                    + "\"level\":\"" + escapeJson(level) + "\","
                    + "\"startDate\":\"" + escapeJson(startDate) + "\","
                    + "\"endDate\":\"" + escapeJson(endDate) + "\""
                    + "}";
        }
    }

    private static String toJsonArray(List<Project> data) {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < data.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(data.get(i).toJson());
        }
        sb.append("]");
        return sb.toString();
    }

    private static String readBody(InputStream inputStream) throws IOException {
        return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    }

    private static String required(Map<String, String> map, String key) {
        String value = map.getOrDefault(key, "").trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(key + "不能为空");
        }
        return value;
    }

    private static String normalizeStatus(String status) {
        if (status == null) {
            return "未开始";
        }
        String value = status.trim();
        if (value.equals("未开始") || value.equals("建设中") || value.equals("已完成") || value.equals("延期")) {
            return value;
        }
        return "未开始";
    }

    private static String normalizeLevel(String level) {
        if (level == null) {
            return "中";
        }
        String value = level.trim();
        if (value.equals("高") || value.equals("中") || value.equals("低")) {
            return value;
        }
        return "中";
    }

    private static String normalizeDate(String date) {
        if (date == null || date.isBlank()) {
            return LocalDate.now().toString();
        }
        try {
            LocalDate.parse(date.trim());
            return date.trim();
        } catch (Exception e) {
            return LocalDate.now().toString();
        }
    }

    private static String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    // 仅处理扁平 JSON 对象，满足本项目表单提交场景
    private static Map<String, String> parseSimpleJson(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null) {
            return map;
        }
        String s = json.trim();
        if (s.startsWith("{")) {
            s = s.substring(1);
        }
        if (s.endsWith("}")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.isBlank()) {
            return map;
        }

        List<String> pairs = splitTopLevel(s);
        for (String pair : pairs) {
            int idx = pair.indexOf(':');
            if (idx <= 0) {
                continue;
            }
            String key = unquote(pair.substring(0, idx).trim());
            String value = unquote(pair.substring(idx + 1).trim());
            map.put(key, value);
        }
        return map;
    }

    private static List<String> splitTopLevel(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (escaped) {
                current.append(c);
                escaped = false;
                continue;
            }
            if (c == '\\') {
                current.append(c);
                escaped = true;
                continue;
            }
            if (c == '"') {
                inString = !inString;
                current.append(c);
                continue;
            }
            if (c == ',' && !inString) {
                out.add(current.toString().trim());
                current.setLength(0);
                continue;
            }
            current.append(c);
        }
        if (!current.isEmpty()) {
            out.add(current.toString().trim());
        }
        return out;
    }

    private static String unquote(String raw) {
        String s = raw;
        if (s.startsWith("\"") && s.endsWith("\"") && s.length() >= 2) {
            s = s.substring(1, s.length() - 1);
        }
        return s.replace("\\\"", "\"").replace("\\n", "\n").replace("\\\\", "\\");
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
    }

    private static void send(HttpExchange exchange, int statusCode, String contentType, String body) throws IOException {
        send(exchange, statusCode, contentType, body.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int statusCode, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(statusCode, body.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(body);
        } finally {
            exchange.close();
        }
    }
}
