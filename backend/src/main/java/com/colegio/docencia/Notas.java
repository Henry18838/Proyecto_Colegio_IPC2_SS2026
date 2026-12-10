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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CU-24 Ingresar y modificar notas. Solo el maestro asignado, solo en ciclo activo y solo si la
 * zona suma 100. La nota final no se guarda: se calcula cada vez a partir de las notas y la ponderación,
 * así siempre está al día cuando cambia una nota o una ponderación.
 */
public final class Notas {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private Notas() {
    }

    public static class Nota {
        public Long estudianteId;
        public BigDecimal nota;
    }

    /** Matriz de notas: una fila por estudiante, con su nota en cada actividad y su nota final. */
    public static Map<String, Object> consultar(long asignacionId, long usuarioId) throws SQLException {
        try (Connection c = Db.get()) {
            Map<String, Object> acc = Docencia.acceso(c, asignacionId, usuarioId);
            return armar(c, asignacionId, acc);
        }
    }

    private static Map<String, Object> armar(Connection c, long asignacionId, Map<String, Object> acc)
            throws SQLException {
        List<Map<String, Object>> actividades = Zona.actividades(c, asignacionId);
        List<Map<String, Object>> estudiantes = Docencia.estudiantes(c, ((Number) acc.get("seccionId")).longValue());

        // notas[estudiante][actividad]
        Map<Long, Map<Long, BigDecimal>> notas = new HashMap<>();
        for (Map<String, Object> f : Sql.filas(c, "SELECT n.estudiante_id AS e, n.actividad_id AS a, n.nota "
                + "FROM notas n JOIN actividades_zona z ON z.id = n.actividad_id WHERE z.asignacion_id = ?",
                asignacionId)) {
            notas.computeIfAbsent(((Number) f.get("e")).longValue(), k -> new HashMap<>())
                    .put(((Number) f.get("a")).longValue(), (BigDecimal) f.get("nota"));
        }

        BigDecimal suma = BigDecimal.ZERO;
        for (Map<String, Object> a : actividades) {
            suma = suma.add((BigDecimal) a.get("ponderacion"));
        }

        List<Map<String, Object>> filas = new ArrayList<>();
        for (Map<String, Object> e : estudiantes) {
            long id = ((Number) e.get("id")).longValue();
            Map<Long, BigDecimal> propias = notas.getOrDefault(id, new HashMap<>());
            Map<String, Object> notasPorActividad = new LinkedHashMap<>();
            BigDecimal final_ = BigDecimal.ZERO;
            for (Map<String, Object> a : actividades) {
                long actId = ((Number) a.get("id")).longValue();
                BigDecimal n = propias.get(actId);
                notasPorActividad.put(String.valueOf(actId), n);
                if (n != null) {
                    // aporte = nota / punteo máximo * ponderación
                    final_ = final_.add(n.multiply((BigDecimal) a.get("ponderacion"))
                            .divide((BigDecimal) a.get("punteoMaximo"), 6, RoundingMode.HALF_UP));
                }
            }
            Map<String, Object> fila = new LinkedHashMap<>(e);
            fila.put("notas", notasPorActividad);
            fila.put("notaFinal", final_.setScale(2, RoundingMode.HALF_UP));
            filas.add(fila);
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("curso", acc.get("curso"));
        r.put("grado", acc.get("grado"));
        r.put("seccion", acc.get("seccion"));
        r.put("editable", Docencia.cicloActivo(acc));
        r.put("zonaDefinida", suma.compareTo(CIEN) == 0);
        r.put("actividades", actividades);
        r.put("estudiantes", filas);
        return r;
    }

    public static Map<String, Object> guardar(long asignacionId, long usuarioId, Long actividadId, List<Nota> lista)
            throws SQLException {
        if (actividadId == null) {
            throw ApiException.badRequest("Elige la actividad que se califica");
        }
        if (lista == null || lista.isEmpty()) {
            throw ApiException.badRequest("No hay notas para guardar");
        }
        try (Connection c = Db.get()) {
            Map<String, Object> acc = Docencia.acceso(c, asignacionId, usuarioId);
            Docencia.exigirCicloActivo(acc); // (b) ciclo cerrado: se rechaza

            // La zona debe estar definida (suma 100) antes de ingresar notas.
            Map<String, Object> zona = Zona.armar(c, asignacionId, acc);
            if (!Boolean.TRUE.equals(zona.get("definida"))) {
                throw ApiException.conflict("Primero define la zona: las ponderaciones deben sumar 100");
            }
            Map<String, Object> actividad = Sql.fila(c, "SELECT nombre, punteo_maximo AS punteo FROM actividades_zona "
                    + "WHERE id = ? AND asignacion_id = ?", actividadId, asignacionId);
            if (actividad == null) {
                throw ApiException.badRequest("La actividad no pertenece a este curso");
            }
            BigDecimal punteo = (BigDecimal) actividad.get("punteo");

            Map<Long, String> nombres = new HashMap<>();
            for (Map<String, Object> e : Docencia.estudiantes(c, ((Number) acc.get("seccionId")).longValue())) {
                nombres.put(((Number) e.get("id")).longValue(), (String) e.get("codigo"));
            }
            List<Nota> validas = new ArrayList<>();
            for (Nota n : lista) {
                if (n.estudianteId == null || !nombres.containsKey(n.estudianteId)) {
                    throw ApiException.badRequest("Hay un estudiante que no pertenece a esta sección");
                }
                if (n.nota == null) {
                    continue; // campo vacío: no se guarda nada para ese estudiante
                }
                // (a) la nota debe estar entre 0 y el punteo máximo de la actividad
                if (n.nota.signum() < 0 || n.nota.compareTo(punteo) > 0) {
                    throw ApiException.badRequest("Nota de " + nombres.get(n.estudianteId) + ": debe estar entre 0 y "
                            + punteo.toPlainString());
                }
                n.nota = n.nota.setScale(2, RoundingMode.HALF_UP);
                validas.add(n);
            }

            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO notas (actividad_id, estudiante_id, nota) "
                    + "VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE nota = VALUES(nota)")) {
                for (Nota n : validas) {
                    ps.setLong(1, actividadId);
                    ps.setLong(2, n.estudianteId);
                    ps.setBigDecimal(3, n.nota);
                    ps.addBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
            c.setAutoCommit(true);
            return armar(c, asignacionId, acc);
        }
    }
}
