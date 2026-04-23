package util;

import java.io.IOException;
import java.net.InetSocketAddress;

import com.sun.net.httpserver.HttpServer;

public class ServerUtil {

    public static HttpServer createServerWithFallback(int startPort, int attempts) throws IOException {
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
}
