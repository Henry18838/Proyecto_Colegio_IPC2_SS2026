package com.colegio.docencia;

import com.colegio.util.ApiException;
import com.colegio.util.Db;
import com.colegio.util.PageResult;
import com.colegio.util.Sql;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * CU-21 y base de CU-22 a 24: los cursos del maestro y la regla de acceso.
 * Un maestro solo puede tocar las asignaciones (curso + sección) que le pertenecen:
 * se comprueba en el servidor con el usuario del token, nunca con lo que mande el navegador.
 */
public final class Docencia {

    private Docencia() {
    }

    /** Cursos y secciones asignados al maestro en el ciclo activo. */
    public static List<Map<String, Object>> misCursos(long usuarioId) throws SQLException {
        try (Connection c = Db.get()) {
            return Sql.filas(c, "SELECT a.id AS asignacionId, cu.codigo AS cursoCodigo, cu.nombre AS curso, "
                    + "nv.nombre AS nivel, g.nombre AS grado, ca.nombre AS carrera, s.nombre AS seccion, "
                    + "(SELECT COUNT(*) FROM inscripciones i WHERE i.seccion_id = s.id) AS inscritos "
                    + "FROM asignaciones a JOIN empleados e ON e.id = a.empleado_id "
                    + "JOIN secciones s ON s.id = a.seccion_id JOIN grados g ON g.id = s.grado_id "
                    + "JOIN niveles nv ON nv.id = g.nivel_id LEFT JOIN carreras ca ON ca.id = g.carrera_id "
                    + "JOIN anios_lectivos al ON al.id = g.anio_lectivo_id JOIN cursos cu ON cu.id = a.curso_id "
                    + "WHERE e.usuario_id = ? AND al.activo = TRUE AND al.cerrado = FALSE "
                    + "ORDER BY nv.orden, g.nombre, s.nombre, cu.nombre", usuarioId);
        }
    }

    /**
     * Devuelve los datos de la asignación si pertenece a este maestro; si no, 403 (CU-21 b, CU-24 c).
     * Trae también el ciclo para decidir si se puede escribir.
     */
    public static Map<String, Object> acceso(Connection c, long asignacionId, long usuarioId) throws SQLException {
        Map<String, Object> a = Sql.fila(c, "SELECT a.id, a.seccion_id AS seccionId, cu.nombre AS curso, "
                + "g.nombre AS grado, s.nombre AS seccion, al.id AS anioId, al.activo, al.cerrado, "
                + "al.fecha_inicio AS inicio, al.fecha_fin AS fin "
                + "FROM asignaciones a JOIN empleados e ON e.id = a.empleado_id "
                + "JOIN secciones s ON s.id = a.seccion_id JOIN grados g ON g.id = s.grado_id "
                + "JOIN anios_lectivos al ON al.id = g.anio_lectivo_id JOIN cursos cu ON cu.id = a.curso_id "
                + "WHERE a.id = ? AND e.usuario_id = ?", asignacionId, usuarioId);
        if (a == null) {
            throw ApiException.forbidden("Acceso denegado: no tienes asignado este curso y sección");
        }
        return a;
    }

    /** Para escribir, el ciclo debe estar activo; en un ciclo cerrado todo queda en solo lectura. */
    public static void exigirCicloActivo(Map<String, Object> acceso) {
        if (!Sql.si(acceso.get("activo")) || Sql.si(acceso.get("cerrado"))) {
            throw ApiException.conflict("El ciclo lectivo ya no está activo: solo se puede consultar");
        }
    }

    public static boolean cicloActivo(Map<String, Object> acceso) {
        return Sql.si(acceso.get("activo")) && !Sql.si(acceso.get("cerrado"));
    }

    /** CU-21: nómina paginada de estudiantes inscritos en la sección. */
    public static Map<String, Object> nomina(long asignacionId, long usuarioId, int page, int size) throws SQLException {
        try (Connection c = Db.get()) {
            Map<String, Object> acc = acceso(c, asignacionId, usuarioId);
            long seccion = ((Number) acc.get("seccionId")).longValue();
            long total = Sql.cuenta(c, "SELECT COUNT(*) FROM inscripciones WHERE seccion_id = ?", seccion);
            List<Map<String, Object>> items = Sql.filas(c, "SELECT e.id, e.codigo, e.nombres, e.apellidos, e.estado "
                    + "FROM inscripciones i JOIN estudiantes e ON e.id = i.estudiante_id WHERE i.seccion_id = ? "
                    + "ORDER BY e.apellidos, e.nombres LIMIT ? OFFSET ?", seccion, size, page * size);
            Map<String, Object> r = new java.util.LinkedHashMap<>();
            r.put("curso", acc.get("curso"));
            r.put("grado", acc.get("grado"));
            r.put("seccion", acc.get("seccion"));
            r.put("cicloActivo", cicloActivo(acc));
            r.put("pagina", new PageResult<>(items, total, page, size));
            return r;
        }
    }

    /** Estudiantes inscritos en la sección de la asignación (para validar y completar la nómina). */
    static List<Map<String, Object>> estudiantes(Connection c, long seccionId) throws SQLException {
        return Sql.filas(c, "SELECT e.id, e.codigo, CONCAT(e.apellidos, ', ', e.nombres) AS nombre "
                + "FROM inscripciones i JOIN estudiantes e ON e.id = i.estudiante_id WHERE i.seccion_id = ? "
                + "ORDER BY e.apellidos, e.nombres", seccionId);
    }
}
