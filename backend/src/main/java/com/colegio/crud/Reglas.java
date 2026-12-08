package com.colegio.crud;

import com.colegio.util.ApiException;
import com.colegio.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

/** Reglas de negocio específicas de cada entidad (se ejecutan antes de guardar). */
public final class Reglas {

    private Reglas() {
    }

    /** CU-06: la fecha de contratación no puede ser futura y el usuario vinculado debe existir. */
    public static void empleado(Map<String, Object> datos, Long id) throws SQLException {
        LocalDate contratacion = (LocalDate) datos.get("fechaContratacion");
        if (contratacion != null && contratacion.isAfter(LocalDate.now())) {
            throw ApiException.badRequest("Fecha de contratación: no puede ser futura");
        }
        Object usuarioId = datos.get("usuarioId");
        if (usuarioId != null) {
            try (Connection c = Db.get();
                 PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM usuarios WHERE id = ?")) {
                ps.setLong(1, (Long) usuarioId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getLong(1) == 0) {
                        throw ApiException.badRequest("ID de usuario: no existe un usuario con ese número");
                    }
                }
            }
        }
    }

    /** CU-07: fechas coherentes, sin traslapes con otros años y sin editar un año cerrado. */
    public static void anioLectivo(Map<String, Object> datos, Long id) throws SQLException {
        LocalDate inicio = (LocalDate) datos.get("fechaInicio");
        LocalDate fin = (LocalDate) datos.get("fechaFin");
        if (fin.isBefore(inicio)) {
            throw ApiException.badRequest("Fecha de fin: no puede ser anterior a la fecha de inicio");
        }
        long idActual = id == null ? 0 : id;

        try (Connection c = Db.get()) {
            if (id != null) {
                try (PreparedStatement ps = c.prepareStatement("SELECT cerrado FROM anios_lectivos WHERE id = ?")) {
                    ps.setLong(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getBoolean(1)) {
                            throw ApiException.conflict("El año lectivo está cerrado y ya no se puede modificar");
                        }
                    }
                }
            }
            String sql = "SELECT COUNT(*) FROM anios_lectivos WHERE id <> ? AND fecha_inicio <= ? AND fecha_fin >= ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, idActual);
                ps.setDate(2, java.sql.Date.valueOf(fin));
                ps.setDate(3, java.sql.Date.valueOf(inicio));
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getLong(1) > 0) {
                        throw ApiException.conflict("Las fechas se traslapan con otro año lectivo");
                    }
                }
            }
        }
    }
}
