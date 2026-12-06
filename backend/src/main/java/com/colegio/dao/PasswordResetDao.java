package com.colegio.dao;

import com.colegio.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class PasswordResetDao {

    /** Invalida los tokens anteriores del usuario y guarda el nuevo (solo su hash). */
    public void crear(long usuarioId, String tokenHash, LocalDateTime expiraEn) throws SQLException {
        try (Connection c = Db.get()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE password_reset_tokens SET usado = TRUE WHERE usuario_id = ? AND usado = FALSE")) {
                ps.setLong(1, usuarioId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO password_reset_tokens (usuario_id, token_hash, expira_en) VALUES (?, ?, ?)")) {
                ps.setLong(1, usuarioId);
                ps.setString(2, tokenHash);
                ps.setTimestamp(3, Timestamp.valueOf(expiraEn));
                ps.executeUpdate();
            }
        }
    }

    /**
     * Si el token existe, no se ha usado y no ha vencido, cambia la contraseña y lo marca como usado
     * en una sola transacción. Devuelve false si el token no es válido.
     */
    public boolean consumir(String tokenHash, String nuevoPasswordHash) throws SQLException {
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                long tokenId;
                long usuarioId;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT id, usuario_id FROM password_reset_tokens "
                                + "WHERE token_hash = ? AND usado = FALSE AND expira_en > ? FOR UPDATE")) {
                    ps.setString(1, tokenHash);
                    ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return false;
                        }
                        tokenId = rs.getLong("id");
                        usuarioId = rs.getLong("usuario_id");
                    }
                }
                new UsuarioDao().updatePassword(c, usuarioId, nuevoPasswordHash);
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE password_reset_tokens SET usado = TRUE WHERE id = ?")) {
                    ps.setLong(1, tokenId);
                    ps.executeUpdate();
                }
                c.commit();
                return true;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
