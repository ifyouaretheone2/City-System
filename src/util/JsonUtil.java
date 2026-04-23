package util;

import java.util.List;

import model.Project;

public class JsonUtil {

    public static String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    public static String toJson(Project p) {
        return "{"
                + "\"id\":" + p.id + ","
                + "\"name\":\"" + escapeJson(p.name) + "\","
                + "\"description\":\"" + escapeJson(p.description) + "\","
                + "\"status\":\"" + escapeJson(p.status) + "\","
                + "\"level\":\"" + escapeJson(p.level) + "\","
                + "\"startDate\":\"" + escapeJson(p.startDate) + "\","
                + "\"endDate\":\"" + escapeJson(p.endDate) + "\""
                + "}";
    }

    public static String toJsonArray(List<Project> data) {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < data.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(toJson(data.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }
}
