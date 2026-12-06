package com.colegio.dao;

import com.colegio.model.Usuario;
import com.colegio.util.Db;
import com.colegio.util.PageResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDao {

    private static final String COLUMNS =
            "id, username, email, password_hash, nombre, rol, activo, created_at";

    private Usuario map(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setNombre(rs.getString("nombre"));
        u.setRol(rs.getString("rol"));
        u.setActivo(rs.getBoolean("activo"));
        Timestamp t = rs.getTimestamp("created_at");
        u.setCreatedAt(t == null ? null : t.toLocalDateTime());
        return u;
    }

    public Usuario findById(long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM usuarios WHERE id = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Busca por nombre de usuario o por correo (para login y recuperación). */
    public Usuario findByUsernameOrEmail(String identifier) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM usuarios WHERE username = ? OR email = ? LIMIT 1";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, identifier);
            ps.setString(2, identifier);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /**
     * Lista paginada con filtros.
     *
     * @param visibleRoles si no es null, solo devuelve usuarios con esos roles
     */
    public PageResult<Usuario> page(String q, String rol, Boolean activo, List<String> visibleRoles,
                                    int page, int size) throws SQLException {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (q != null && !q.trim().isEmpty()) {
            where.append(" AND (username LIKE ? OR nombre LIKE ? OR email LIKE ?)");
            String like = "%" + q.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (rol != null && !rol.isEmpty()) {
            where.append(" AND rol = ?");
            params.add(rol);
        }
        if (activo != null) {
            where.append(" AND activo = ?");
            params.add(activo);
        }
        if (visibleRoles != null && !visibleRoles.isEmpty()) {
            where.append(" AND rol IN (");
            for (int i = 0; i < visibleRoles.size(); i++) {
                where.append(i == 0 ? "?" : ",?");
                params.add(visibleRoles.get(i));
            }
            where.append(")");
        }

        try (Connection c = Db.get()) {
            long total;
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM usuarios" + where)) {
                bind(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }

            List<Usuario> items = new ArrayList<>();
            String sql = "SELECT " + COLUMNS + " FROM usuarios" + where
                    + " ORDER BY id DESC LIMIT ? OFFSET ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                bind(ps, params);
                ps.setInt(params.size() + 1, size);
                ps.setInt(params.size() + 2, page * size);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(map(rs));
                    }
                }
            }
            return new PageResult<>(items, total, page, size);
        }
    }

    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    public long insert(Usuario u) throws SQLException {
        String sql = "INSERT INTO usuarios (username, email, password_hash, nombre, rol, activo) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPasswordHash());
            ps.setString(4, u.getNombre());
            ps.setString(5, u.getRol());
            ps.setBoolean(6, u.isActivo());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    /** Actualiza los datos del usuario; si passwordHash no es null también cambia la contraseña. */
    public void update(Usuario u) throws SQLException {
        boolean conPassword = u.getPasswordHash() != null;
        String sql = "UPDATE usuarios SET username = ?, email = ?, nombre = ?, rol = ?"
                + (conPassword ? ", password_hash = ?" : "") + " WHERE id = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, u.getUsername());
            ps.setString(i++, u.getEmail());
            ps.setString(i++, u.getNombre());
            ps.setString(i++, u.getRol());
            if (conPassword) {
                ps.setString(i++, u.getPasswordHash());
            }
            ps.setLong(i, u.getId());
            ps.executeUpdate();
        }
    }

    public void setActivo(long id, boolean activo) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("UPDATE usuarios SET activo = ? WHERE id = ?")) {
            ps.setBoolean(1, activo);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void updatePassword(Connection c, long id, String hash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE usuarios SET password_hash = ? WHERE id = ?")) {
            ps.setString(1, hash);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    /** Super Admins activos sin contar a excludeId (use 0 para contarlos todos). */
    public long countSuperAdminsActivos(long excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE rol = 'SUPER_ADMIN' AND activo = TRUE AND id <> ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    /** true si ya existe otro usuario con ese username o correo. */
    public boolean existeUsernameOCorreo(String username, String email, long excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE (username = ? OR email = ?) AND id <> ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, email);
            ps.setLong(3, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1) > 0;
            }
        }
    }
}
