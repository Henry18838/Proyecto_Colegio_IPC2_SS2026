package com.colegio.crud;

import com.colegio.util.Db;
import com.colegio.util.PageResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Acceso a datos genérico: arma el SQL a partir de la descripción (EntityDef) de la tabla. */
public class CrudDao {

    private final EntityDef def;

    public CrudDao(EntityDef def) {
        this.def = def;
    }

    // ---------------- SQL base ----------------

    private String selectList() {
        StringBuilder sb = new StringBuilder("t.id AS id");
        for (Col c : def.columnas) {
            sb.append(", t.").append(c.columna).append(" AS `").append(c.json).append('`');
        }
        if (def.columnaActivo != null) {
            sb.append(", t.").append(def.columnaActivo).append(" AS activo");
        }
        if (!def.extraSelect.isEmpty()) {
            sb.append(", ").append(def.extraSelect);
        }
        return sb.toString();
    }

    private String from() {
        return " FROM " + def.tabla + " t " + def.joins;
    }

    private Map<String, Object> mapear(ResultSet rs) throws SQLException {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("id", rs.getLong("id"));
        for (Col c : def.columnas) {
            fila.put(c.json, leer(rs, c));
        }
        if (def.columnaActivo != null) {
            fila.put("activo", rs.getBoolean("activo"));
        }
        for (String alias : def.aliasExtra) {
            fila.put(alias, rs.getObject(alias));
        }
        return fila;
    }

    private Object leer(ResultSet rs, Col c) throws SQLException {
        switch (c.tipo) {
            case INT: {
                int v = rs.getInt(c.json);
                return rs.wasNull() ? null : (Object) v;
            }
            case LONG: {
                long v = rs.getLong(c.json);
                return rs.wasNull() ? null : (Object) v;
            }
            case DECIMAL:
                return rs.getBigDecimal(c.json);
            case DATE: {
                java.sql.Date d = rs.getDate(c.json);
                return d == null ? null : d.toLocalDate();
            }
            case BOOL:
                return rs.getBoolean(c.json);
            default:
                return rs.getString(c.json);
        }
    }

    private void asignar(PreparedStatement ps, int indice, Object valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.NULL);
        } else if (valor instanceof LocalDate) {
            ps.setDate(indice, java.sql.Date.valueOf((LocalDate) valor));
        } else {
            ps.setObject(indice, valor);
        }
    }

    // ---------------- consultas ----------------

    public PageResult<Map<String, Object>> page(String q, Map<String, String> filtros, Boolean activo,
                                                int page, int size) throws SQLException {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (q != null && !q.trim().isEmpty()) {
            List<String> partes = new ArrayList<>();
            for (Col c : def.columnas) {
                if (c.buscable) {
                    partes.add("t." + c.columna + " LIKE ?");
                    params.add("%" + q.trim() + "%");
                }
            }
            if (!partes.isEmpty()) {
                where.append(" AND (").append(String.join(" OR ", partes)).append(")");
            }
        }
        for (Map.Entry<String, String> f : filtros.entrySet()) {
            String condicion = def.filtrosSql.get(f.getKey());
            if (condicion != null) {
                if (f.getValue() != null && !f.getValue().isEmpty()) {
                    where.append(" AND ").append(condicion);
                    params.add(f.getValue());
                }
                continue;
            }
            Col c = def.buscarPorJson(f.getKey());
            if (c == null || f.getValue() == null || f.getValue().isEmpty()) {
                continue;
            }
            where.append(" AND t.").append(c.columna).append(" = ?");
            params.add(f.getValue());
        }
        if (activo != null && def.columnaActivo != null) {
            where.append(" AND t.").append(def.columnaActivo).append(" = ?");
            params.add(activo);
        }

        try (Connection c = Db.get()) {
            long total;
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*)" + from() + where)) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }

            List<Map<String, Object>> items = new ArrayList<>();
            String sql = "SELECT " + selectList() + from() + where + " ORDER BY " + def.orden + " LIMIT ? OFFSET ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                ps.setInt(params.size() + 1, size);
                ps.setInt(params.size() + 2, page * size);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(mapear(rs));
                    }
                }
            }
            return new PageResult<>(items, total, page, size);
        }
    }

    public Map<String, Object> find(long id) throws SQLException {
        String sql = "SELECT " + selectList() + from() + " WHERE t.id = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    // ---------------- escritura ----------------

    public long insert(Map<String, Object> datos) throws SQLException {
        List<String> columnas = new ArrayList<>();
        List<Object> valores = new ArrayList<>();
        for (Col c : def.columnas) {
            if (!c.soloLectura && datos.containsKey(c.json)) {
                columnas.add(c.columna);
                valores.add(datos.get(c.json));
            }
        }
        if (def.columnaActivo != null) {
            columnas.add(def.columnaActivo);
            valores.add(Boolean.TRUE);
        }
        String sql = "INSERT INTO " + def.tabla + " (" + String.join(", ", columnas) + ") VALUES ("
                + String.join(", ", Collections.nCopies(columnas.size(), "?")) + ")";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < valores.size(); i++) {
                asignar(ps, i + 1, valores.get(i));
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public void update(long id, Map<String, Object> datos) throws SQLException {
        List<String> asignaciones = new ArrayList<>();
        List<Object> valores = new ArrayList<>();
        for (Col c : def.columnas) {
            if (!c.soloLectura && datos.containsKey(c.json)) {
                asignaciones.add(c.columna + " = ?");
                valores.add(datos.get(c.json));
            }
        }
        if (asignaciones.isEmpty()) {
            return;
        }
        String sql = "UPDATE " + def.tabla + " SET " + String.join(", ", asignaciones) + " WHERE id = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < valores.size(); i++) {
                asignar(ps, i + 1, valores.get(i));
            }
            ps.setLong(valores.size() + 1, id);
            ps.executeUpdate();
        }
    }

    public void setActivo(long id, boolean activo) throws SQLException {
        String sql = "UPDATE " + def.tabla + " SET " + def.columnaActivo + " = ? WHERE id = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(
                "DELETE FROM " + def.tabla + " WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    /** true si ya existe otro registro con ese valor en la columna (para campos únicos). */
    public boolean existeUnico(Col col, Object valor, long excluirId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + def.tabla + " WHERE " + col.columna + " = ? AND id <> ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            asignar(ps, 1, valor);
            ps.setLong(2, excluirId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1) > 0;
            }
        }
    }
}
