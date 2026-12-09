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
import java.sql.Types;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;

/**
 * CU-19 Registrar pago. Todo en una transacción con el estudiante bloqueado (FOR UPDATE): dos
 * secretarias que cobran lo mismo a la vez no pueden duplicar el pago.
 */
public final class Pagos {

    private Pagos() {
    }

    public static long registrar(long estudianteId, String concepto, Integer mes, Long actividadId,
                                 BigDecimal monto, String observaciones, long secretariaId) throws SQLException {
        // (b) monto mayor que cero
        if (monto == null || monto.signum() <= 0) {
            throw ApiException.badRequest("Monto: debe ser mayor que 0");
        }
        if (concepto == null || !Arrays.asList("INSCRIPCION", "COLEGIATURA", "ACTIVIDAD").contains(concepto)) {
            throw ApiException.badRequest("Concepto: elige Inscripción, Colegiatura o Actividad");
        }
        if (observaciones != null && observaciones.length() > 200) {
            throw ApiException.badRequest("Observaciones: máximo 200 caracteres");
        }
        monto = monto.setScale(2, java.math.RoundingMode.HALF_UP);

        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                long id = procesar(c, estudianteId, concepto, mes, actividadId, monto, observaciones, secretariaId);
                c.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static long procesar(Connection c, long estudianteId, String concepto, Integer mes, Long actividadId,
                                 BigDecimal monto, String observaciones, long secretariaId) throws SQLException {
        if (Sql.numero(c, "SELECT id FROM estudiantes WHERE id = ? FOR UPDATE", estudianteId) == null) {
            throw ApiException.badRequest("Estudiante: no existe");
        }

        Long inscripcionId = null;
        if ("ACTIVIDAD".equals(concepto)) {
            actividadId = validarActividad(c, estudianteId, actividadId, monto);
            mes = null;
        } else {
            actividadId = null;
            // (c) sin inscripción en el ciclo activo no se cobra inscripción ni colegiatura
            java.util.Map<String, Object> insc = Sql.fila(c,
                    "SELECT i.id, g.cuota_inscripcion AS ci, g.cuota_mensual AS cm, a.fecha_inicio AS ini, a.fecha_fin AS fin "
                            + "FROM inscripciones i JOIN anios_lectivos a ON a.id = i.anio_lectivo_id "
                            + "JOIN secciones s ON s.id = i.seccion_id JOIN grados g ON g.id = s.grado_id "
                            + "WHERE i.estudiante_id = ? AND a.activo = TRUE AND a.cerrado = FALSE", estudianteId);
            if (insc == null) {
                throw ApiException.conflict("El estudiante no está inscrito en el ciclo activo: no se pueden registrar "
                        + "pagos de inscripción ni de colegiatura");
            }
            inscripcionId = ((Number) insc.get("id")).longValue();

            if ("INSCRIPCION".equals(concepto)) {
                BigDecimal cuota = (BigDecimal) insc.get("ci");
                exigirCuota(cuota, "de inscripción");
                if (Sql.cuenta(c, "SELECT COUNT(*) FROM pagos WHERE inscripcion_id = ? AND concepto = 'INSCRIPCION'",
                        inscripcionId) > 0) {
                    throw ApiException.conflict("La inscripción ya está pagada");
                }
                exigirMontoExacto(monto, cuota);
                mes = null;
            } else {
                BigDecimal cuota = (BigDecimal) insc.get("cm");
                exigirCuota(cuota, "mensual");
                validarMes(mes, (LocalDate) insc.get("ini"), (LocalDate) insc.get("fin"));
                if (Sql.cuenta(c, "SELECT COUNT(*) FROM pagos WHERE inscripcion_id = ? AND concepto = 'COLEGIATURA' "
                        + "AND mes = ?", inscripcionId, mes) > 0) {
                    throw ApiException.conflict("El mes " + mes + " de colegiatura ya está pagado");
                }
                exigirMontoExacto(monto, cuota);
            }
        }

        try (PreparedStatement ps = c.prepareStatement("INSERT INTO pagos (estudiante_id, inscripcion_id, concepto, mes, "
                + "actividad_id, monto, fecha_pago, secretaria_id, observaciones) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, estudianteId);
            asignarLargo(ps, 2, inscripcionId);
            ps.setString(3, concepto);
            if (mes == null) {
                ps.setNull(4, Types.TINYINT);
            } else {
                ps.setInt(4, mes);
            }
            asignarLargo(ps, 5, actividadId);
            ps.setBigDecimal(6, monto);
            ps.setDate(7, java.sql.Date.valueOf(LocalDate.now()));
            ps.setLong(8, secretariaId);
            if (observaciones == null || observaciones.trim().isEmpty()) {
                ps.setNull(9, Types.VARCHAR);
            } else {
                ps.setString(9, observaciones.trim());
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private static Long validarActividad(Connection c, long estudianteId, Long actividadId, BigDecimal monto)
            throws SQLException {
        if (actividadId == null) {
            throw ApiException.badRequest("Actividad: elige la actividad que se paga");
        }
        java.util.Map<String, Object> act = Sql.fila(c, "SELECT costo, activa FROM actividades_colegio WHERE id = ?",
                actividadId);
        if (act == null) {
            throw ApiException.badRequest("Actividad: no existe");
        }
        if (!Boolean.TRUE.equals(toBoolean(act.get("activa")))) {
            throw ApiException.conflict("La actividad está desactivada");
        }
        if (Sql.cuenta(c, "SELECT COUNT(*) FROM pagos WHERE estudiante_id = ? AND actividad_id = ?",
                estudianteId, actividadId) > 0) {
            throw ApiException.conflict("Esa actividad ya está pagada por el estudiante");
        }
        exigirMontoExacto(monto, (BigDecimal) act.get("costo"));
        return actividadId;
    }

    private static Boolean toBoolean(Object v) {
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        return v instanceof Number && ((Number) v).intValue() != 0;
    }

    private static void exigirCuota(BigDecimal cuota, String tipo) {
        if (cuota == null || cuota.signum() <= 0) {
            throw ApiException.conflict("El grado no tiene cuota " + tipo
                    + " definida: configúrala en la pantalla de Grados antes de cobrar");
        }
    }

    private static void exigirMontoExacto(BigDecimal monto, BigDecimal esperado) {
        if (monto.compareTo(esperado) != 0) {
            throw ApiException.badRequest("Monto: debe ser exactamente Q " + esperado.setScale(2).toPlainString());
        }
    }

    /** El mes debe estar entre los meses que cubre el año lectivo. */
    private static void validarMes(Integer mes, LocalDate inicio, LocalDate fin) {
        if (mes == null || mes < 1 || mes > 12) {
            throw ApiException.badRequest("Mes: elige un mes de 1 a 12");
        }
        for (YearMonth ym = YearMonth.from(inicio); !ym.isAfter(YearMonth.from(fin)); ym = ym.plusMonths(1)) {
            if (ym.getMonthValue() == mes) {
                return;
            }
        }
        throw ApiException.badRequest("Mes: no corresponde al año lectivo activo");
    }

    private static void asignarLargo(PreparedStatement ps, int i, Long v) throws SQLException {
        if (v == null) {
            ps.setNull(i, Types.BIGINT);
        } else {
            ps.setLong(i, v);
        }
    }
}
