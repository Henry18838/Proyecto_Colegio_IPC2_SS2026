package com.colegio.finanzas;

import com.colegio.util.ApiException;
import com.colegio.util.Db;
import com.colegio.util.Sql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CU-20 Emitir comprobante. El número es correlativo y único. Si el pago ya tiene comprobante,
 * se devuelve el mismo (reimpresión) y nunca se genera otro número.
 */
public final class Comprobantes {

    private static final int INTENTOS = 5;

    private Comprobantes() {
    }

    public static Map<String, Object> emitir(long pagoId, long usuarioId) throws SQLException {
        try (Connection c = Db.get()) {
            if (Sql.numero(c, "SELECT id FROM pagos WHERE id = ?", pagoId) == null) {
                throw ApiException.notFound("No se encontró el pago");
            }
            boolean reimpreso = true;
            if (Sql.numero(c, "SELECT id FROM comprobantes WHERE pago_id = ?", pagoId) == null) {
                reimpreso = !crear(c, pagoId, usuarioId);
            }
            Map<String, Object> datos = datos(c, pagoId);
            datos.put("reimpreso", reimpreso);
            return datos;
        }
    }

    /**
     * Toma el siguiente número (máximo + 1). Si dos secretarias lo piden a la vez y chocan en la
     * clave única, se reintenta con el número siguiente. Devuelve true si este llamado lo creó.
     */
    private static boolean crear(Connection c, long pagoId, long usuarioId) throws SQLException {
        for (int i = 0; i < INTENTOS; i++) {
            long numero = Sql.cuenta(c, "SELECT COALESCE(MAX(numero), 0) + 1 FROM comprobantes");
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO comprobantes (pago_id, numero, fecha_emision, "
                    + "emitido_por) VALUES (?, ?, ?, ?)")) {
                ps.setLong(1, pagoId);
                ps.setLong(2, numero);
                ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                ps.setLong(4, usuarioId);
                ps.executeUpdate();
                return true;
            } catch (SQLIntegrityConstraintViolationException e) {
                // Otro proceso emitió el comprobante de este pago, o tomó el mismo número.
                if (Sql.numero(c, "SELECT id FROM comprobantes WHERE pago_id = ?", pagoId) != null) {
                    return false;
                }
            }
        }
        throw ApiException.conflict("No se pudo asignar el número de comprobante; inténtalo de nuevo");
    }

    private static Map<String, Object> datos(Connection c, long pagoId) throws SQLException {
        Map<String, Object> fila = Sql.fila(c,
                "SELECT cm.numero, cm.fecha_emision AS fechaEmision, ue.username AS emitidoPor, "
                        + "p.id AS pagoId, p.concepto, p.mes, p.monto, p.fecha_pago AS fechaPago, p.observaciones, "
                        + "us.username AS registradoPor, act.nombre AS actividad, "
                        + "e.codigo AS estudianteCodigo, CONCAT(e.nombres, ' ', e.apellidos) AS estudiante, "
                        + "al.nombre AS anio, g.nombre AS grado, s.nombre AS seccion "
                        + "FROM comprobantes cm JOIN pagos p ON p.id = cm.pago_id "
                        + "JOIN estudiantes e ON e.id = p.estudiante_id JOIN usuarios us ON us.id = p.secretaria_id "
                        + "JOIN usuarios ue ON ue.id = cm.emitido_por "
                        + "LEFT JOIN actividades_colegio act ON act.id = p.actividad_id "
                        + "LEFT JOIN inscripciones i ON i.id = p.inscripcion_id "
                        + "LEFT JOIN secciones s ON s.id = i.seccion_id LEFT JOIN grados g ON g.id = s.grado_id "
                        + "LEFT JOIN anios_lectivos al ON al.id = i.anio_lectivo_id WHERE cm.pago_id = ?", pagoId);
        return new LinkedHashMap<>(fila);
    }
}
