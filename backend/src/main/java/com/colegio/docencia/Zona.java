package com.colegio.docencia;

import com.colegio.util.ApiException;
import com.colegio.util.Db;
import com.colegio.util.Sql;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CU-23 Definir zona y ponderación. El maestro envía la lista completa de actividades y el servidor
 * la valida (la suma de ponderaciones debe ser exactamente 100) y la sincroniza en una transacción.
 */
public final class Zona {

    private static final BigDecimal CIEN = new BigDecimal("100.00");

    private Zona() {
    }

    public static class Actividad {
        public Long id;
        public String nombre;
        public BigDecimal punteoMaximo;
        public BigDecimal ponderacion;
    }

    public static Map<String, Object> consultar(long asignacionId, long usuarioId) throws SQLException {
        try (Connection c = Db.get()) {
            Map<String, Object> acc = Docencia.acceso(c, asignacionId, usuarioId);
            return armar(c, asignacionId, acc);
        }
    }

    /** Actividades actuales, con cuántas notas tiene cada una y la suma de ponderaciones. */
    static Map<String, Object> armar(Connection c, long asignacionId, Map<String, Object> acc) throws SQLException {
        List<Map<String, Object>> actividades = actividades(c, asignacionId);
        BigDecimal suma = BigDecimal.ZERO;
        for (Map<String, Object> a : actividades) {
            suma = suma.add((BigDecimal) a.get("ponderacion"));
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("curso", acc.get("curso"));
        r.put("grado", acc.get("grado"));
        r.put("seccion", acc.get("seccion"));
        r.put("editable", Docencia.cicloActivo(acc));
        r.put("actividades", actividades);
        r.put("sumaPonderacion", suma);
        r.put("definida", suma.compareTo(CIEN) == 0);
        return r;
    }

    static List<Map<String, Object>> actividades(Connection c, long asignacionId) throws SQLException {
        return Sql.filas(c, "SELECT z.id, z.nombre, z.punteo_maximo AS punteoMaximo, z.ponderacion, "
                + "(SELECT COUNT(*) FROM notas n WHERE n.actividad_id = z.id) AS notasRegistradas "
                + "FROM actividades_zona z WHERE z.asignacion_id = ? ORDER BY z.id", asignacionId);
    }

    public static Map<String, Object> guardar(long asignacionId, long usuarioId, List<Actividad> nuevas,
                                              boolean confirmar) throws SQLException {
        if (nuevas == null || nuevas.isEmpty()) {
            throw ApiException.badRequest("Agrega al menos una actividad a la zona");
        }
        validarCampos(nuevas);

        try (Connection c = Db.get()) {
            Map<String, Object> acc = Docencia.acceso(c, asignacionId, usuarioId);
            Docencia.exigirCicloActivo(acc); // (c) ciclo cerrado: solo lectura

            c.setAutoCommit(false);
            try {
                // Se bloquea la asignación: dos cambios simultáneos de la zona se hacen uno después del otro.
                Sql.numero(c, "SELECT id FROM asignaciones WHERE id = ? FOR UPDATE", asignacionId);
                aplicar(c, asignacionId, nuevas, confirmar);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
            return armar(c, asignacionId, acc);
        }
    }

    private static void validarCampos(List<Actividad> lista) {
        BigDecimal suma = BigDecimal.ZERO;
        Set<String> nombres = new HashSet<>();
        for (Actividad a : lista) {
            if (a.nombre == null || a.nombre.trim().isEmpty()) {
                throw ApiException.badRequest("Toda actividad necesita un nombre");
            }
            a.nombre = a.nombre.trim();
            if (a.nombre.length() > 100) {
                throw ApiException.badRequest("Nombre: máximo 100 caracteres (" + a.nombre + ")");
            }
            if (!nombres.add(a.nombre.toLowerCase())) {
                throw ApiException.badRequest("La actividad \"" + a.nombre + "\" está repetida");
            }
            if (a.punteoMaximo == null || a.punteoMaximo.signum() <= 0 || a.punteoMaximo.compareTo(new BigDecimal("9999.99")) > 0) {
                throw ApiException.badRequest("Punteo máximo de \"" + a.nombre + "\": debe ser mayor que 0");
            }
            if (a.ponderacion == null || a.ponderacion.signum() <= 0 || a.ponderacion.compareTo(CIEN) > 0) {
                throw ApiException.badRequest("Ponderación de \"" + a.nombre + "\": debe ser mayor que 0 y no pasar de 100");
            }
            a.punteoMaximo = a.punteoMaximo.setScale(2, RoundingMode.HALF_UP);
            a.ponderacion = a.ponderacion.setScale(2, RoundingMode.HALF_UP);
            suma = suma.add(a.ponderacion);
        }
        // (a) suma distinta de 100: error con el detalle
        if (suma.compareTo(CIEN) != 0) {
            BigDecimal diferencia = CIEN.subtract(suma);
            throw ApiException.badRequest("La suma de las ponderaciones es " + suma.toPlainString() + " y debe ser 100 ("
                    + (diferencia.signum() > 0 ? "faltan " + diferencia.toPlainString()
                    : "sobran " + diferencia.negate().toPlainString()) + ")");
        }
    }

    private static void aplicar(Connection c, long asignacionId, List<Actividad> nuevas, boolean confirmar)
            throws SQLException {
        Map<Long, Map<String, Object>> existentes = new HashMap<>();
        for (Map<String, Object> a : actividades(c, asignacionId)) {
            existentes.put(((Number) a.get("id")).longValue(), a);
        }

        Set<Long> conservadas = new HashSet<>();
        List<Actividad> porActualizar = new ArrayList<>();
        List<Actividad> porCrear = new ArrayList<>();
        for (Actividad a : nuevas) {
            if (a.id == null) {
                porCrear.add(a);
                continue;
            }
            Map<String, Object> actual = existentes.get(a.id);
            if (actual == null) {
                throw ApiException.badRequest("La actividad \"" + a.nombre + "\" no pertenece a este curso");
            }
            conservadas.add(a.id);
            long notas = ((Number) actual.get("notasRegistradas")).longValue();
            boolean cambio = ((BigDecimal) actual.get("punteoMaximo")).compareTo(a.punteoMaximo) != 0
                    || ((BigDecimal) actual.get("ponderacion")).compareTo(a.ponderacion) != 0;
            if (cambio && notas > 0) {
                BigDecimal maxima = (BigDecimal) Sql.fila(c, "SELECT MAX(nota) AS maxima FROM notas WHERE actividad_id = ?",
                        a.id).get("maxima");
                if (maxima != null && maxima.compareTo(a.punteoMaximo) > 0) {
                    throw ApiException.conflict("\"" + a.nombre + "\" ya tiene una nota de " + maxima.toPlainString()
                            + "; el punteo máximo no puede ser menor");
                }
                // (b) actividad con notas: se exige confirmar; las notas finales se recalculan solas
                if (!confirmar) {
                    throw ApiException.conflict("La actividad \"" + a.nombre + "\" ya tiene " + notas
                            + " nota(s). Confirma el cambio para recalcular las notas finales");
                }
            }
            porActualizar.add(a);
        }
        for (Map.Entry<Long, Map<String, Object>> e : existentes.entrySet()) {
            if (!conservadas.contains(e.getKey())) {
                long notas = ((Number) e.getValue().get("notasRegistradas")).longValue();
                if (notas > 0) {
                    throw ApiException.conflict("La actividad \"" + e.getValue().get("nombre")
                            + "\" tiene notas registradas y no se puede quitar");
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM actividades_zona WHERE id = ?")) {
                    ps.setLong(1, e.getKey());
                    ps.executeUpdate();
                }
            }
        }
        for (Actividad a : porActualizar) {
            try (PreparedStatement ps = c.prepareStatement("UPDATE actividades_zona SET nombre = ?, punteo_maximo = ?, "
                    + "ponderacion = ? WHERE id = ?")) {
                ps.setString(1, a.nombre);
                ps.setBigDecimal(2, a.punteoMaximo);
                ps.setBigDecimal(3, a.ponderacion);
                ps.setLong(4, a.id);
                ps.executeUpdate();
            }
        }
        for (Actividad a : porCrear) {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO actividades_zona (asignacion_id, nombre, "
                    + "punteo_maximo, ponderacion) VALUES (?, ?, ?, ?)")) {
                ps.setLong(1, asignacionId);
                ps.setString(2, a.nombre);
                ps.setBigDecimal(3, a.punteoMaximo);
                ps.setBigDecimal(4, a.ponderacion);
                ps.executeUpdate();
            }
        }
    }
}
