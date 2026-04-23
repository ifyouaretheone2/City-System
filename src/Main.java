import java.io.IOException;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpServer;

import controller.ProjectHandler;
import controller.StaticHandler;
import service.ProjectService;
import util.ServerUtil;

public class Main {
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) throws IOException {
        ProjectService.seedData();
        HttpServer server = ServerUtil.createServerWithFallback(DEFAULT_PORT, 20);
        server.createContext("/", new StaticHandler());
        server.createContext("/api/projects", new ProjectHandler());
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("城市街道项目管理系统已启动: http://localhost:" + server.getAddress().getPort());
    }
}
