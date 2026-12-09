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

    // ------------------------------------------------------------------
    // Lote B: estructura académica
    // ------------------------------------------------------------------

    /** Primer valor numérico de una consulta, o null si no hay filas. */
    private static Long uno(String sql, Object... params) throws SQLException {
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                long v = rs.getLong(1);
                return rs.wasNull() ? null : v;
            }
        }
    }

    private static long contar(String sql, Object... params) throws SQLException {
        Long v = uno(sql, params);
        return v == null ? 0 : v;
    }

    private static String texto(String sql, Object... params) throws SQLException {
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** El año debe existir y no estar cerrado: un ciclo cerrado ya no cambia su estructura. */
    private static void exigirAnioAbierto(Long anioId) throws SQLException {
        Long cerrado = anioId == null ? null : uno("SELECT cerrado FROM anios_lectivos WHERE id = ?", anioId);
        if (cerrado == null) {
            throw ApiException.badRequest("Año lectivo: no existe");
        }
        if (cerrado == 1) {
            throw ApiException.conflict("El año lectivo está cerrado: su estructura ya no se puede modificar");
        }
    }

    /** Año lectivo al que pertenece un grado (error si el grado no existe). */
    private static Long anioDeGrado(Object gradoId) throws SQLException {
        Long anio = uno("SELECT anio_lectivo_id FROM grados WHERE id = ?", gradoId);
        if (anio == null) {
            throw ApiException.badRequest("Grado: no existe");
        }
        return anio;
    }

    /** CU-08: el nombre no se repite dentro del nivel. */
    public static void plantillaGrado(Map<String, Object> datos, Long id) throws SQLException {
        Object nivel = datos.get("nivelId");
        if (contar("SELECT COUNT(*) FROM niveles WHERE id = ?", nivel) == 0) {
            throw ApiException.badRequest("Nivel: no existe");
        }
        if ((Integer) datos.get("numSecciones") > 20) {
            throw ApiException.badRequest("Número de secciones: máximo 20");
        }
        if (contar("SELECT COUNT(*) FROM plantilla_grados WHERE nivel_id = ? AND nombre = ? AND id <> ?",
                nivel, datos.get("nombre"), id == null ? 0 : id) > 0) {
            throw ApiException.conflict("Ya existe un grado con ese nombre en el nivel");
        }
    }

    /** CU-09: año abierto, carrera solo en Diversificado y nombre único por nivel y carrera. */
    public static void grado(Map<String, Object> datos, Long id) throws SQLException {
        exigirAnioAbierto((Long) datos.get("anioLectivoId"));
        if (id != null) {
            exigirAnioAbierto(anioDeGrado(id));
        }
        String nivel = texto("SELECT nombre FROM niveles WHERE id = ?", datos.get("nivelId"));
        if (nivel == null) {
            throw ApiException.badRequest("Nivel: no existe");
        }
        Long carrera = (Long) datos.get("carreraId");
        if ("Diversificado".equals(nivel)) {
            if (carrera == null) {
                throw ApiException.badRequest("Carrera: los grados de Diversificado deben tener una carrera");
            }
            if (contar("SELECT COUNT(*) FROM carreras WHERE id = ? AND activa = TRUE", carrera) == 0) {
                throw ApiException.badRequest("Carrera: no existe o está desactivada");
            }
        } else if (carrera != null) {
            throw ApiException.badRequest("Carrera: solo los grados de Diversificado llevan carrera");
        }
        if (contar("SELECT COUNT(*) FROM grados WHERE anio_lectivo_id = ? AND nivel_id = ? AND nombre = ? "
                        + "AND carrera_id <=> ? AND id <> ?",
                datos.get("anioLectivoId"), datos.get("nivelId"), datos.get("nombre"), carrera,
                id == null ? 0 : id) > 0) {
            throw ApiException.conflict("Ya existe un grado con ese nombre en el mismo nivel y año lectivo");
        }
    }

    /** CU-09 (c): un grado con estudiantes inscritos en el ciclo activo no se desactiva. */
    public static void estadoGrado(long id, boolean activo) throws SQLException {
        if (!activo && contar("SELECT COUNT(*) FROM inscripciones i JOIN secciones s ON s.id = i.seccion_id "
                + "JOIN anios_lectivos a ON a.id = i.anio_lectivo_id WHERE s.grado_id = ? AND a.activo = TRUE",
                id) > 0) {
            throw ApiException.conflict("El grado tiene estudiantes inscritos en el ciclo activo; no se puede desactivar");
        }
    }

    /** CU-09: sección con nombre único en el grado, año abierto y cupo coherente con los inscritos. */
    public static void seccion(Map<String, Object> datos, Long id) throws SQLException {
        Object grado = datos.get("gradoId");
        exigirAnioAbierto(anioDeGrado(grado));
        if (contar("SELECT COUNT(*) FROM secciones WHERE grado_id = ? AND nombre = ? AND id <> ?",
                grado, datos.get("nombre"), id == null ? 0 : id) > 0) {
            throw ApiException.conflict("Ya existe una sección con ese nombre en el grado");
        }
        if (id != null) {
            long inscritos = contar("SELECT COUNT(*) FROM inscripciones WHERE seccion_id = ?", id);
            if ((Integer) datos.get("cupoMaximo") < inscritos) {
                throw ApiException.conflict("Cupo máximo: la sección ya tiene " + inscritos
                        + " estudiantes inscritos");
            }
        }
    }

    /** CU-09 (c): sección con inscripciones del ciclo activo no se puede desactivar. */
    public static void estadoSeccion(long id, boolean activo) throws SQLException {
        if (!activo && contar("SELECT COUNT(*) FROM inscripciones i JOIN anios_lectivos a "
                + "ON a.id = i.anio_lectivo_id WHERE i.seccion_id = ? AND a.activo = TRUE", id) > 0) {
            throw ApiException.conflict("La sección tiene estudiantes inscritos en el ciclo activo; no se puede desactivar");
        }
    }

    /** CU-11 (b): un curso que está en un currículo vigente no se desactiva hasta quitarlo de ahí. */
    public static void estadoCurso(long id, boolean activo) throws SQLException {
        if (activo) {
            return;
        }
        long grados = contar("SELECT COUNT(*) FROM curriculo c JOIN grados g ON g.id = c.grado_id "
                + "JOIN anios_lectivos a ON a.id = g.anio_lectivo_id WHERE c.curso_id = ? AND a.cerrado = FALSE", id);
        if (grados > 0) {
            throw ApiException.conflict("El curso está en el currículo de " + grados
                    + " grado(s) vigente(s); quítalo del currículo antes de desactivarlo");
        }
    }

    /** CU-12: el curso existe y está activo, no se repite y el ciclo del grado sigue abierto. */
    public static void curriculo(Map<String, Object> datos, Long id) throws SQLException {
        Object grado = datos.get("gradoId");
        Object curso = datos.get("cursoId");
        exigirAnioAbierto(anioDeGrado(grado));
        Long activo = uno("SELECT activo FROM cursos WHERE id = ?", curso);
        if (activo == null) {
            throw ApiException.badRequest("Curso: no existe");
        }
        if (activo == 0) {
            throw ApiException.badRequest("Curso: está desactivado");
        }
        if (contar("SELECT COUNT(*) FROM curriculo WHERE grado_id = ? AND curso_id = ? AND id <> ?",
                grado, curso, id == null ? 0 : id) > 0) {
            throw ApiException.conflict("Ese curso ya está en el currículo del grado");
        }
    }

    /** CU-12: no se quita un curso del currículo si el ciclo está cerrado o ya tiene maestros asignados. */
    public static void quitarCurriculo(long id) throws SQLException {
        Long grado = uno("SELECT grado_id FROM curriculo WHERE id = ?", id);
        Long curso = uno("SELECT curso_id FROM curriculo WHERE id = ?", id);
        exigirAnioAbierto(anioDeGrado(grado));
        if (contar("SELECT COUNT(*) FROM asignaciones a JOIN secciones s ON s.id = a.seccion_id "
                + "WHERE s.grado_id = ? AND a.curso_id = ?", grado, curso) > 0) {
            throw ApiException.conflict(
                    "El curso tiene maestros asignados en las secciones del grado; quita primero esas asignaciones");
        }
    }

    /** CU-13: año activo, currículo definido, curso del currículo y maestro activo. */
    public static void asignacion(Map<String, Object> datos, Long id) throws SQLException {
        Object seccion = datos.get("seccionId");
        Object curso = datos.get("cursoId");
        Long grado = uno("SELECT grado_id FROM secciones WHERE id = ? AND activa = TRUE", seccion);
        if (grado == null) {
            throw ApiException.badRequest("Sección: no existe o está desactivada");
        }
        Long anioActivo = uno("SELECT a.activo FROM grados g JOIN anios_lectivos a ON a.id = g.anio_lectivo_id "
                + "WHERE g.id = ?", grado);
        if (anioActivo == null || anioActivo == 0) {
            throw ApiException.conflict("Solo se pueden asignar maestros en secciones del año lectivo activo");
        }
        if (contar("SELECT COUNT(*) FROM curriculo WHERE grado_id = ?", grado) == 0) {
            throw ApiException.badRequest("La sección no tiene currículo: define primero el currículo del grado");
        }
        if (contar("SELECT COUNT(*) FROM curriculo WHERE grado_id = ? AND curso_id = ?", grado, curso) == 0) {
            throw ApiException.badRequest("Curso: no pertenece al currículo del grado de la sección");
        }
        if (contar("SELECT COUNT(*) FROM empleados WHERE id = ? AND puesto = 'MAESTRO' AND activo = TRUE",
                datos.get("empleadoId")) == 0) {
            throw ApiException.badRequest("Maestro: elige un empleado activo con puesto de Maestro");
        }
        if (contar("SELECT COUNT(*) FROM asignaciones WHERE seccion_id = ? AND curso_id = ? AND id <> ?",
                seccion, curso, id == null ? 0 : id) > 0) {
            throw ApiException.conflict(
                    "Ese curso ya tiene maestro en la sección. Usa Editar sobre la asignación para reemplazarlo");
        }
    }

    // ------------------------------------------------------------------
    // Lote C: estudiantes
    // ------------------------------------------------------------------

    /** CU-15: fecha de nacimiento no futura, tipo de sangre válido y usuario vinculado existente. */
    public static void estudiante(Map<String, Object> datos, Long id) throws SQLException {
        LocalDate nacimiento = (LocalDate) datos.get("fechaNacimiento");
        if (nacimiento.isAfter(LocalDate.now())) {
            throw ApiException.badRequest("Fecha de nacimiento: no puede ser futura");
        }
        String sangre = (String) datos.get("tipoSangre");
        if (sangre != null && !sangre.matches("^(A|B|AB|O)[+-]$")) {
            throw ApiException.badRequest("Tipo de sangre: usa un formato como A+, O-, AB+");
        }
        Object usuarioId = datos.get("usuarioId");
        if (usuarioId != null && contar("SELECT COUNT(*) FROM usuarios WHERE id = ?", usuarioId) == 0) {
            throw ApiException.badRequest("ID de usuario: no existe un usuario con ese número");
        }
    }

    /** CU-15 (b): el estudiante existe y solo hay un encargado principal. */
    public static void encargado(Map<String, Object> datos, Long id) throws SQLException {
        Object estudiante = datos.get("estudianteId");
        if (contar("SELECT COUNT(*) FROM estudiantes WHERE id = ?", estudiante) == 0) {
            throw ApiException.badRequest("Estudiante: no existe");
        }
        if (Boolean.TRUE.equals(datos.get("principal")) && contar(
                "SELECT COUNT(*) FROM encargados WHERE estudiante_id = ? AND principal = TRUE AND id <> ?",
                estudiante, id == null ? 0 : id) > 0) {
            throw ApiException.conflict(
                    "El estudiante ya tiene un encargado principal; desmárcalo en el otro antes de continuar");
        }
    }
}
