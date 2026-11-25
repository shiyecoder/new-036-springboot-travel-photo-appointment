package com.travelshot.common;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 请求参数解析：前端传来的 JSON 值可能是 String 或 Number，这里统一转换。
 */
public final class ParamUtil {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter[] DATE_TIMES = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
    };

    private ParamUtil() {
    }

    public static String str(Object o) {
        return o == null ? null : String.valueOf(o).trim();
    }

    public static Long longVal(Object o) {
        String s = str(o);
        if (s == null || s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return null;
        }
        return Long.valueOf(s);
    }

    public static Integer intVal(Object o) {
        String s = str(o);
        if (s == null || s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return null;
        }
        return Integer.valueOf(s);
    }

    public static Integer intVal(Object o, int def) {
        Integer v = intVal(o);
        return v == null ? def : v;
    }

    public static LocalDate date(Object o) {
        String s = str(o);
        if (s == null || s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return null;
        }
        try {
            return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s, DATE);
        } catch (DateTimeParseException e) {
            throw new BizException(400, "日期格式不正确：" + s);
        }
    }

    /** 日期时间解析：支持 yyyy-MM-dd HH:mm(:ss) 与 ISO 的 T 分隔 */
    public static LocalDateTime dateTime(Object o) {
        String s = str(o);
        if (s == null || s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return null;
        }
        for (DateTimeFormatter f : DATE_TIMES) {
            try {
                return LocalDateTime.parse(s, f);
            } catch (DateTimeParseException ignored) {
                // 尝试下一种格式
            }
        }
        LocalDate d = date(s);
        return d == null ? null : d.atStartOfDay();
    }
}
