package controller;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import model.Project;
import repository.ProjectRepository;
import service.ProjectService;
import util.HttpUtil;
import util.IOUtil;
import util.JsonUtil;
import util.SimpleJsonParser;

public class ProjectHandler implements HttpHandler {
    private final ProjectService service = new ProjectService();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        HttpUtil.addCorsHeaders(exchange);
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
                        sendMethodNotAllowed(exchange);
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
                        sendMethodNotAllowed(exchange);
                        return;
                }
            }

            sendNotFound(exchange);
        } catch (NumberFormatException e) {
            sendBadRequest(exchange, "ID格式错误");
        } catch (Exception e) {
            String message = "{\"message\":\"" + JsonUtil.escapeJson(e.getMessage() == null ? "服务器错误" : e.getMessage()) + "\"}";
            HttpUtil.send(exchange, 500, "application/json; charset=utf-8", message);
        }
    }

    private void listProjects(HttpExchange exchange) throws IOException {
        String queryString = exchange.getRequestURI().getQuery();
        Map<String, String> queryParams = parseQuery(queryString);

        ProjectRepository.FilterParams params = new ProjectRepository.FilterParams();
        params.keyword = queryParams.get("keyword");
        params.status = queryParams.get("status");
        params.level = queryParams.get("level");
        params.startDateFrom = queryParams.get("startDateFrom");
        params.startDateTo = queryParams.get("startDateTo");
        params.sortBy = queryParams.get("sortBy");
        params.sortDir = queryParams.get("sortDir");

        try {
            String pageStr = queryParams.get("page");
            params.page = pageStr != null ? Integer.parseInt(pageStr) : 1;
        } catch (NumberFormatException e) {
            params.page = 1;
        }

        try {
            String pageSizeStr = queryParams.get("pageSize");
            params.pageSize = pageSizeStr != null ? Integer.parseInt(pageSizeStr) : 10;
        } catch (NumberFormatException e) {
            params.pageSize = 10;
        }

        ProjectRepository.PageResult result = service.listByFilter(params);

        String json = "{"
                + "\"data\":" + JsonUtil.toJsonArray(result.data) + ","
                + "\"total\":" + result.total + ","
                + "\"page\":" + result.page + ","
                + "\"pageSize\":" + result.pageSize + ","
                + "\"totalPages\":" + result.totalPages
                + "}";

        HttpUtil.send(exchange, 200, "application/json; charset=utf-8", json);
    }

    private Map<String, String> parseQuery(String queryString) {
        Map<String, String> params = new HashMap<>();
        if (queryString == null || queryString.isEmpty()) {
            return params;
        }

        String[] pairs = queryString.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = decodeURL(pair.substring(0, idx));
                String value = idx < pair.length() - 1 ? decodeURL(pair.substring(idx + 1)) : "";
                params.put(key, value);
            }
        }
        return params;
    }

    private String decodeURL(String s) {
        try {
            return URLDecoder.decode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return s;
        }
    }

    private void createProject(HttpExchange exchange) throws IOException {
        String body = IOUtil.readBody(exchange.getRequestBody());
        Map<String, String> map = SimpleJsonParser.parseSimpleJson(body);
        Project project = service.createProject(map);
        String json = "{\"message\":\"创建成功\",\"data\":" + JsonUtil.toJson(project) + "}";
        HttpUtil.send(exchange, 201, "application/json; charset=utf-8", json);
    }

    private void updateProject(HttpExchange exchange, int id) throws IOException {
        String body = IOUtil.readBody(exchange.getRequestBody());
        Map<String, String> map = SimpleJsonParser.parseSimpleJson(body);
        Project updated = service.updateProject(id, map);
        if (updated != null) {
            String json = "{\"message\":\"更新成功\",\"data\":" + JsonUtil.toJson(updated) + "}";
            HttpUtil.send(exchange, 200, "application/json; charset=utf-8", json);
        } else {
            sendNotFound(exchange, "项目不存在");
        }
    }

    private void deleteProject(HttpExchange exchange, int id) throws IOException {
        if (service.deleteProject(id)) {
            HttpUtil.send(exchange, 200, "application/json; charset=utf-8", "{\"message\":\"删除成功\"}");
        } else {
            sendNotFound(exchange, "项目不存在");
        }
    }

    private void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        HttpUtil.send(exchange, 405, "application/json; charset=utf-8", "{\"message\":\"Method Not Allowed\"}");
    }

    private void sendNotFound(HttpExchange exchange) throws IOException {
        sendNotFound(exchange, "Not Found");
    }

    private void sendNotFound(HttpExchange exchange, String message) throws IOException {
        HttpUtil.send(exchange, 404, "application/json; charset=utf-8", "{\"message\":\"" + JsonUtil.escapeJson(message) + "\"}");
    }

    private void sendBadRequest(HttpExchange exchange, String message) throws IOException {
        HttpUtil.send(exchange, 400, "application/json; charset=utf-8", "{\"message\":\"" + JsonUtil.escapeJson(message) + "\"}");
    }
}
