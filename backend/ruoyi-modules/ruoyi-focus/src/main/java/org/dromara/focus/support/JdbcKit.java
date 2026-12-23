package org.dromara.focus.support;

import cn.hutool.core.util.IdUtil;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** 2.0 增量业务轻量 JDBC 工具：camel 化、参数化执行、雪花 ID。 */
public final class JdbcKit {
    private JdbcKit() {}
    public static long id() { return IdUtil.getSnowflakeNextId(); }
    public static String now() { return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); }

    public static Object val(Object v) {
        if (v instanceof Timestamp ts) return ts.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        if (v instanceof java.sql.Date d) return d.toLocalDate().toString();
        if (v instanceof LocalDateTime t) return t.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        if (v instanceof LocalDate d) return d.toString();
        if (v instanceof byte[] b) return new String(b, java.nio.charset.StandardCharsets.UTF_8);
        return v;
    }

    private static String camel(String s) {
        StringBuilder sb = new StringBuilder(); boolean up = false;
        for (char c : s.toCharArray()) { if (c == '_') { up = true; } else { sb.append(up ? Character.toUpperCase(c) : c); up = false; } }
        return sb.toString();
    }

    public static Map<String, Object> camelMap(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        row.forEach((k, v) -> out.put(camel(k.toLowerCase()), val(v)));
        return out;
    }

    public static List<Map<String, Object>> rows(JdbcTemplate jdbc, String sql, Object... args) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList(sql, args)) list.add(camelMap(r));
        return list;
    }

    public static Map<String, Object> one(JdbcTemplate jdbc, String sql, Object... args) {
        List<Map<String, Object>> l = rows(jdbc, sql, args);
        return l.isEmpty() ? null : l.get(0);
    }

    public static Map<String, Object> page(JdbcTemplate jdbc, String sql, String countSql, Object... args) {
        List<Map<String, Object>> rows = rows(jdbc, sql, args);
        Long total = jdbc.queryForObject(countSql, Long.class, args);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rows", rows); m.put("total", total == null ? rows.size() : total);
        return m;
    }

    public static long insert(JdbcTemplate jdbc, String sql, Object... args) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            return ps;
        }, kh);
        Number key = kh.getKey();
        return key == null ? 0L : key.longValue();
    }

    public static String str(Map<String, Object> m, String k) { Object v = m == null ? null : m.get(k); return v == null ? null : String.valueOf(v); }
    public static String str(Map<String, Object> m, String k, String def) { String v = str(m, k); return v == null || v.isBlank() ? def : v; }
    public static long lng(Map<String, Object> m, String k, long def) {
        Object v = m == null ? null : m.get(k);
        if (v instanceof Number n) return n.longValue();
        try { return v == null ? def : Long.parseLong(String.valueOf(v)); } catch (Exception e) { return def; }
    }
    public static double dbl(Map<String, Object> m, String k, double def) {
        Object v = m == null ? null : m.get(k);
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof BigDecimal b) return b.doubleValue();
        try { return v == null ? def : Double.parseDouble(String.valueOf(v)); } catch (Exception e) { return def; }
    }
}
