package com.colegio.crud;

import com.colegio.util.ApiException;
import com.colegio.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * CU-16 Inscribir estudiante. Todo ocurre en una transacción con la sección bloqueada
 * (SELECT ... FOR UPDATE): así, dos secretarias que inscriben a la vez en la última plaza
 * no pueden pasarse del cupo.
 */
public final class Inscripciones {

    private Inscripciones() {
    }

    public static long inscribir(long estudianteId, long seccionId, long secretariaId) throws SQLException {
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                long id = procesar(c, estudianteId, seccionId, secretariaId);
                c.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static long procesar(Connection c, long estudianteId, long seccionId, long secretariaId)
            throws SQLException {
        // 1. Debe existir un año lectivo activo.
        Long anio = numero(c, "SELECT id FROM anios_lectivos WHERE activo = TRUE AND cerrado = FALSE");
        if (anio == null) {
            throw ApiException.conflict("No hay un año lectivo activo: no se puede inscribir");
        }

        // 2. El estudiante debe existir y estar Activo (CU-15 d, CU-16 c).
        String estado = texto(c, "SELECT estado FROM estudiantes WHERE id = ? FOR UPDATE", estudianteId);
        if (estado == null) {
            throw ApiException.badRequest("Estudiante: no existe");
        }
        if (!"ACTIVO".equals(estado)) {
            throw ApiException.conflict("El estudiante está "
                    + ("GRADUADO".equals(estado) ? "graduado" : "inactivo") + " y no puede inscribirse");
        }

        // 3. Se bloquea la sección para contar el cupo sin que otra inscripción se cuele.
        Long grado = null;
        int cupo = 0;
        boolean activa = false;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT grado_id, cupo_maximo, activa FROM secciones WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, seccionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    grado = rs.getLong(1);
                    cupo = rs.getInt(2);
                    activa = rs.getBoolean(3);
                }
            }
        }
        if (grado == null) {
            throw ApiException.badRequest("Sección: no existe");
        }
        if (!activa) {
            throw ApiException.conflict("La sección está desactivada");
        }

        // 4. El grado debe ser del año activo, estar activo y tener currículo.
        Long anioGrado = numero(c, "SELECT anio_lectivo_id FROM grados WHERE id = ? AND activo = TRUE", grado);
        if (anioGrado == null || !anioGrado.equals(anio)) {
            throw ApiException.badRequest("La sección no pertenece al año lectivo activo");
        }
        if (cuenta(c, "SELECT COUNT(*) FROM curriculo WHERE grado_id = ?", grado) == 0) {
            throw ApiException.conflict("El grado no tiene currículo: no está habilitado para inscripciones");
        }

        // 5. Una sola inscripción por ciclo (CU-16 a).
        if (cuenta(c, "SELECT COUNT(*) FROM inscripciones WHERE estudiante_id = ? AND anio_lectivo_id = ?",
                estudianteId, anio) > 0) {
            throw ApiException.conflict("El estudiante ya está inscrito en el ciclo activo");
        }

        // 6. Cupo (CU-16 b): si no hay, se sugieren las otras secciones del grado con plazas libres.
        long inscritos = cuenta(c, "SELECT COUNT(*) FROM inscripciones WHERE seccion_id = ?", seccionId);
        if (inscritos >= cupo) {
            throw ApiException.conflict("La sección no tiene cupo. " + sugerencias(c, grado, seccionId));
        }

        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO inscripciones (estudiante_id, seccion_id, anio_lectivo_id, fecha, secretaria_id) "
                        + "VALUES (?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, estudianteId);
            ps.setLong(2, seccionId);
            ps.setLong(3, anio);
            ps.setDate(4, java.sql.Date.valueOf(LocalDate.now()));
            ps.setLong(5, secretariaId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private static String sugerencias(Connection c, long grado, long seccionActual) throws SQLException {
        List<String> libres = new ArrayList<>();
        String sql = "SELECT s.nombre, s.cupo_maximo - (SELECT COUNT(*) FROM inscripciones i WHERE i.seccion_id = s.id) "
                + "AS libres FROM secciones s WHERE s.grado_id = ? AND s.activa = TRUE AND s.id <> ? "
                + "HAVING libres > 0 ORDER BY s.nombre";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, grado);
            ps.setLong(2, seccionActual);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    libres.add(rs.getString(1) + " (" + rs.getInt(2) + " libres)");
                }
            }
        }
        return libres.isEmpty()
                ? "Ninguna otra sección del grado tiene cupo."
                : "Secciones con cupo en este grado: " + String.join(", ", libres) + ".";
    }

    private static Long numero(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }

    private static long cuenta(Connection c, String sql, Object... params) throws SQLException {
        Long v = numero(c, sql, params);
        return v == null ? 0 : v;
    }

    private static String texto(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }
}
