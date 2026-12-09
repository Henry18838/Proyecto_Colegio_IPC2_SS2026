package com.colegio.finanzas;

import com.colegio.util.ApiException;
import com.colegio.util.Db;
import com.colegio.util.Sql;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** CU-18 Generar solvencia: solo se emite si no hay saldo exigible a la fecha. */
public final class Solvencias {

    private Solvencias() {
    }

    public static Map<String, Object> emitir(long estudianteId, long usuarioId) throws SQLException {
        try (Connection c = Db.get()) {
            Map<String, Object> cuenta = EstadoCuenta.de(c, estudianteId);
            if (cuenta.get("inscripcion") == null) {
                throw ApiException.conflict("El estudiante no está inscrito en el ciclo activo: no se puede emitir solvencia");
            }
            BigDecimal saldo = (BigDecimal) cuenta.get("saldoExigible");
            if (saldo.signum() > 0) {
                throw ApiException.conflict("El estudiante tiene un saldo pendiente de Q "
                        + saldo.setScale(2).toPlainString() + " a la fecha: no se emite la solvencia");
            }
            Number anioId = (Number) ((Map<?, ?>) cuenta.get("anioLectivo")).get("id");
            long id;
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO solvencias (estudiante_id, anio_lectivo_id, "
                    + "fecha_emision, emitida_por) VALUES (?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, estudianteId);
                ps.setLong(2, anioId.longValue());
                ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                ps.setLong(4, usuarioId);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    id = keys.getLong(1);
                }
            }
            return datos(c, id);
        }
    }

    public static Map<String, Object> obtener(long id) throws SQLException {
        try (Connection c = Db.get()) {
            return datos(c, id);
        }
    }

    public static List<Map<String, Object>> listar(Long estudianteId) throws SQLException {
        try (Connection c = Db.get()) {
            String sql = base() + (estudianteId == null ? "" : " WHERE sv.estudiante_id = ?")
                    + " ORDER BY sv.fecha_emision DESC, sv.id DESC LIMIT 100";
            return estudianteId == null ? Sql.filas(c, sql) : Sql.filas(c, sql, estudianteId);
        }
    }

    private static Map<String, Object> datos(Connection c, long id) throws SQLException {
        Map<String, Object> fila = Sql.fila(c, base() + " WHERE sv.id = ?", id);
        if (fila == null) {
            throw ApiException.notFound("No se encontró la solvencia");
        }
        return fila;
    }

    private static String base() {
        return "SELECT sv.id AS folio, sv.fecha_emision AS fechaEmision, u.username AS emitidaPor, "
                + "e.codigo AS estudianteCodigo, CONCAT(e.nombres, ' ', e.apellidos) AS estudiante, "
                + "al.nombre AS anio, g.nombre AS grado, s.nombre AS seccion "
                + "FROM solvencias sv JOIN estudiantes e ON e.id = sv.estudiante_id "
                + "JOIN usuarios u ON u.id = sv.emitida_por JOIN anios_lectivos al ON al.id = sv.anio_lectivo_id "
                + "LEFT JOIN inscripciones i ON i.estudiante_id = sv.estudiante_id AND i.anio_lectivo_id = sv.anio_lectivo_id "
                + "LEFT JOIN secciones s ON s.id = i.seccion_id LEFT JOIN grados g ON g.id = s.grado_id";
    }
}
