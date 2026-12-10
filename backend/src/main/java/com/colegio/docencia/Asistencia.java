package com.colegio.docencia;

import com.colegio.util.ApiException;
import com.colegio.util.Db;
import com.colegio.util.Sql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** CU-22 Registrar asistencia diaria: presente, ausente o con excusa, editable mientras el ciclo esté activo. */
public final class Asistencia {

    private static final List<String> ESTADOS = Arrays.asList("PRESENTE", "AUSENTE", "EXCUSA");

    private Asistencia() {
    }

    public static class Registro {
        public Long estudianteId;
        public String estado;
    }

    /** Nómina del día: cada estudiante con su estado ya registrado (o null si aún no se marca). */
    public static Map<String, Object> consultar(long asignacionId, long usuarioId, String fechaTexto) throws SQLException {
        LocalDate fecha = parsear(fechaTexto);
        try (Connection c = Db.get()) {
            Map<String, Object> acc = Docencia.acceso(c, asignacionId, usuarioId);
            long seccion = ((Number) acc.get("seccionId")).longValue();
            List<Map<String, Object>> estudiantes = Docencia.estudiantes(c, seccion);
            Map<Long, String> marcados = new LinkedHashMap<>();
            for (Map<String, Object> f : Sql.filas(c, "SELECT estudiante_id AS id, estado FROM asistencia "
                    + "WHERE asignacion_id = ? AND fecha = ?", asignacionId, java.sql.Date.valueOf(fecha))) {
                marcados.put(((Number) f.get("id")).longValue(), (String) f.get("estado"));
            }
            for (Map<String, Object> e : estudiantes) {
                e.put("estado", marcados.get(((Number) e.get("id")).longValue()));
            }
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("fecha", fecha);
            r.put("yaRegistrada", !marcados.isEmpty());
            r.put("cicloActivo", Docencia.cicloActivo(acc));
            r.put("estudiantes", estudiantes);
            return r;
        }
    }

    public static void guardar(long asignacionId, long usuarioId, String fechaTexto, List<Registro> registros)
            throws SQLException {
        LocalDate fecha = parsear(fechaTexto);
        if (registros == null || registros.isEmpty()) {
            throw ApiException.badRequest("Marca la asistencia de al menos un estudiante");
        }
        try (Connection c = Db.get()) {
            Map<String, Object> acc = Docencia.acceso(c, asignacionId, usuarioId);
            Docencia.exigirCicloActivo(acc);

            // (b) la fecha debe caer dentro del ciclo activo (y no puede ser futura)
            LocalDate inicio = (LocalDate) acc.get("inicio");
            LocalDate fin = (LocalDate) acc.get("fin");
            if (fecha.isBefore(inicio) || fecha.isAfter(fin)) {
                throw ApiException.badRequest("Fecha: queda fuera del ciclo activo (" + inicio + " a " + fin + ")");
            }
            if (fecha.isAfter(LocalDate.now())) {
                throw ApiException.badRequest("Fecha: no se puede registrar asistencia de un día futuro");
            }

            Set<Long> inscritos = new HashSet<>();
            for (Map<String, Object> e : Docencia.estudiantes(c, ((Number) acc.get("seccionId")).longValue())) {
                inscritos.add(((Number) e.get("id")).longValue());
            }
            for (Registro r : registros) {
                if (r.estudianteId == null || !inscritos.contains(r.estudianteId)) {
                    throw ApiException.badRequest("Hay un estudiante que no pertenece a esta sección");
                }
                if (r.estado == null || !ESTADOS.contains(r.estado)) {
                    throw ApiException.badRequest("Estado: usa Presente, Ausente o Excusa");
                }
            }

            c.setAutoCommit(false);
            try {
                // (a) si ya existía la asistencia de ese día, se actualiza en lugar de duplicarse
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO asistencia (asignacion_id, estudiante_id, "
                        + "fecha, estado) VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE estado = VALUES(estado)")) {
                    for (Registro r : registros) {
                        ps.setLong(1, asignacionId);
                        ps.setLong(2, r.estudianteId);
                        ps.setDate(3, java.sql.Date.valueOf(fecha));
                        ps.setString(4, r.estado);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static LocalDate parsear(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("Fecha: el formato no es válido");
        }
    }
}
