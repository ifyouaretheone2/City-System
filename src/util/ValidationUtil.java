package util;

import java.time.LocalDate;
import java.util.Map;

public class ValidationUtil {

    public static String required(Map<String, String> map, String key) {
        String value = map.getOrDefault(key, "").trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(key + "不能为空");
        }
        return value;
    }

    public static String normalizeStatus(String status) {
        if (status == null) {
            return "未开始";
        }
        String value = status.trim();
        if (value.equals("未开始") || value.equals("建设中") || value.equals("已完成") || value.equals("延期")) {
            return value;
        }
        return "未开始";
    }

    public static String normalizeLevel(String level) {
        if (level == null) {
            return "中";
        }
        String value = level.trim();
        if (value.equals("高") || value.equals("中") || value.equals("低")) {
            return value;
        }
        return "中";
    }

    public static String normalizeDate(String date) {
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
}
