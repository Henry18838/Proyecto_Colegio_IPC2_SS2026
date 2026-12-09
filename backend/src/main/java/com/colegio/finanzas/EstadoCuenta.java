package com.colegio.finanzas;

import com.colegio.util.ApiException;
import com.colegio.util.Db;
import com.colegio.util.Sql;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Estado de cuenta de un estudiante en el año lectivo activo (CU-19, CU-18 y, más adelante, CU-31).
 *
 * Regla de lo exigible: la inscripción y cada mes de colegiatura cuyo primer día ya llegó.
 * Un mes futuro se puede pagar por adelantado, pero no cuenta como deuda ni impide la solvencia.
 * Los cargos con cuota Q0 (grado sin cuota configurada) no se cobran.
 */
public final class EstadoCuenta {

    private EstadoCuenta() {
    }

    public static Map<String, Object> de(long estudianteId) throws SQLException {
        try (Connection c = Db.get()) {
            return de(c, estudianteId);
        }
    }

    public static Map<String, Object> de(Connection c, long estudianteId) throws SQLException {
        Map<String, Object> est = Sql.fila(c, "SELECT id, codigo, nombres, apellidos, estado FROM estudiantes "
                + "WHERE id = ?", estudianteId);
        if (est == null) {
            throw ApiException.notFound("No se encontró el estudiante");
        }

        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("estudiante", est);

        Map<String, Object> anio = Sql.fila(c, "SELECT id, nombre, fecha_inicio AS fechaInicio, fecha_fin AS fechaFin "
                + "FROM anios_lectivos WHERE activo = TRUE AND cerrado = FALSE");
        resultado.put("anioLectivo", anio);

        Map<String, Object> insc = anio == null ? null : Sql.fila(c,
                "SELECT i.id, s.nombre AS seccion, g.nombre AS grado, nv.nombre AS nivel, ca.nombre AS carrera, "
                        + "g.cuota_inscripcion AS cuotaInscripcion, g.cuota_mensual AS cuotaMensual "
                        + "FROM inscripciones i JOIN secciones s ON s.id = i.seccion_id "
                        + "JOIN grados g ON g.id = s.grado_id JOIN niveles nv ON nv.id = g.nivel_id "
                        + "LEFT JOIN carreras ca ON ca.id = g.carrera_id "
                        + "WHERE i.estudiante_id = ? AND i.anio_lectivo_id = ?", estudianteId, anio.get("id"));
        resultado.put("inscripcion", insc);

        // Todos los pagos del estudiante, con su comprobante si ya se emitió.
        List<Map<String, Object>> pagos = Sql.filas(c,
                "SELECT p.id, p.concepto, p.mes, p.monto, p.fecha_pago AS fechaPago, p.inscripcion_id AS inscripcionId, "
                        + "a.nombre AS actividad, u.username AS registradoPor, cm.numero AS comprobante "
                        + "FROM pagos p LEFT JOIN actividades_colegio a ON a.id = p.actividad_id "
                        + "JOIN usuarios u ON u.id = p.secretaria_id LEFT JOIN comprobantes cm ON cm.pago_id = p.id "
                        + "WHERE p.estudiante_id = ? ORDER BY p.fecha_pago DESC, p.id DESC", estudianteId);
        resultado.put("pagos", pagos);

        List<Map<String, Object>> cargos = new ArrayList<>();
        BigDecimal saldoExigible = BigDecimal.ZERO;
        BigDecimal saldoTotal = BigDecimal.ZERO;

        if (insc != null) {
            long inscId = ((Number) insc.get("id")).longValue();
            BigDecimal cuotaInsc = (BigDecimal) insc.get("cuotaInscripcion");
            BigDecimal cuotaMes = (BigDecimal) insc.get("cuotaMensual");

            if (cuotaInsc.signum() > 0) {
                Map<String, Object> pago = buscar(pagos, inscId, "INSCRIPCION", null);
                Map<String, Object> cargo = cargo("INSCRIPCION", null, null, cuotaInsc, pago, true);
                cargos.add(cargo);
            }
            if (cuotaMes.signum() > 0) {
                LocalDate inicio = (LocalDate) anio.get("fechaInicio");
                LocalDate fin = (LocalDate) anio.get("fechaFin");
                YearMonth hoy = YearMonth.now();
                for (YearMonth ym = YearMonth.from(inicio); !ym.isAfter(YearMonth.from(fin)); ym = ym.plusMonths(1)) {
                    Map<String, Object> pago = buscar(pagos, inscId, "COLEGIATURA", ym.getMonthValue());
                    cargos.add(cargo("COLEGIATURA", ym.getMonthValue(), ym.getYear(), cuotaMes, pago, !ym.isAfter(hoy)));
                }
            }
            for (Map<String, Object> cg : cargos) {
                if (!(Boolean) cg.get("pagado")) {
                    BigDecimal monto = (BigDecimal) cg.get("monto");
                    saldoTotal = saldoTotal.add(monto);
                    if ((Boolean) cg.get("exigible")) {
                        saldoExigible = saldoExigible.add(monto);
                    }
                }
            }
        }
        resultado.put("cargos", cargos);
        resultado.put("saldoExigible", saldoExigible);
        resultado.put("saldoTotal", saldoTotal);
        return resultado;
    }

    private static Map<String, Object> buscar(List<Map<String, Object>> pagos, long inscId, String concepto, Integer mes) {
        for (Map<String, Object> p : pagos) {
            Object pi = p.get("inscripcionId");
            if (pi != null && ((Number) pi).longValue() == inscId && concepto.equals(p.get("concepto"))
                    && (mes == null || (p.get("mes") != null && ((Number) p.get("mes")).intValue() == mes))) {
                return p;
            }
        }
        return null;
    }

    private static Map<String, Object> cargo(String concepto, Integer mes, Integer anio, BigDecimal monto,
                                             Map<String, Object> pago, boolean exigible) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("concepto", concepto);
        m.put("mes", mes);
        m.put("anio", anio);
        m.put("monto", monto);
        m.put("exigible", exigible);
        m.put("pagado", pago != null);
        m.put("pagoId", pago == null ? null : pago.get("id"));
        m.put("fechaPago", pago == null ? null : pago.get("fechaPago"));
        m.put("comprobante", pago == null ? null : pago.get("comprobante"));
        return m;
    }
}
