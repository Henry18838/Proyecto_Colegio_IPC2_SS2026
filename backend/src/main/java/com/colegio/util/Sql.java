package com.colegio.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Consultas pequeñas reutilizables: un valor, un conteo, un texto o una lista de filas. */
public final class Sql {

    private Sql() {
    }

    private static PreparedStatement preparar(Connection c, String sql, Object... params) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
        return ps;
    }

    /** Interpreta un BOOLEAN de MySQL, que puede llegar como Boolean o como 0/1. */
    public static boolean si(Object v) {
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        return v instanceof Number && ((Number) v).intValue() != 0;
    }

    /** Primer valor numérico, o null si no hay filas. */
    public static Long numero(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = preparar(c, sql, params); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            long v = rs.getLong(1);
            return rs.wasNull() ? null : v;
        }
    }

    public static long cuenta(Connection c, String sql, Object... params) throws SQLException {
        Long v = numero(c, sql, params);
        return v == null ? 0 : v;
    }

    public static String texto(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = preparar(c, sql, params); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    /** Cada fila como mapa columna -> valor; las fechas salen como LocalDate / LocalDateTime. */
    public static List<Map<String, Object>> filas(Connection c, String sql, Object... params) throws SQLException {
        List<Map<String, Object>> lista = new ArrayList<>();
        try (PreparedStatement ps = preparar(c, sql, params); ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData md = rs.getMetaData();
            while (rs.next()) {
                Map<String, Object> fila = new LinkedHashMap<>();
                for (int i = 1; i <= md.getColumnCount(); i++) {
                    Object v = rs.getObject(i);
                    if (v instanceof java.sql.Date) {
                        v = ((java.sql.Date) v).toLocalDate();
                    } else if (v instanceof java.sql.Timestamp) {
                        v = ((java.sql.Timestamp) v).toLocalDateTime();
                    }
                    fila.put(md.getColumnLabel(i), v);
                }
                lista.add(fila);
            }
        }
        return lista;
    }

    /** Primera fila o null. */
    public static Map<String, Object> fila(Connection c, String sql, Object... params) throws SQLException {
        List<Map<String, Object>> f = filas(c, sql, params);
        return f.isEmpty() ? null : f.get(0);
    }
}
