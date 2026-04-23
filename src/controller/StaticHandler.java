package controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import util.HttpUtil;

public class StaticHandler implements HttpHandler {
    private static final String STATIC_DIR = "web";
    private static final String DEFAULT_FILE = "index.html";

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if ("/".equals(path)) {
            path = "/" + DEFAULT_FILE;
        }

        String filePath = STATIC_DIR + path;

        if (path.endsWith(".css")) {
            serveStaticFile(exchange, filePath, "text/css; charset=utf-8");
        } else if (path.endsWith(".js")) {
            serveStaticFile(exchange, filePath, "application/javascript; charset=utf-8");
        } else if (path.endsWith(".html") || path.endsWith(".htm")) {
            serveStaticFile(exchange, filePath, "text/html; charset=utf-8");
        } else {
            serveStaticFile(exchange, STATIC_DIR + "/" + DEFAULT_FILE, "text/html; charset=utf-8");
        }
    }

    private void serveStaticFile(HttpExchange exchange, String filePath, String contentType) throws IOException {
        Path file = Path.of(filePath);
        if (!Files.exists(file)) {
            HttpUtil.send(exchange, 404, "text/plain; charset=utf-8", "404 Not Found: " + filePath);
            return;
        }
        byte[] body = Files.readAllBytes(file);
        HttpUtil.send(exchange, 200, contentType, body);
    }
}
