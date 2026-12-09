package com.colegio.crud;

import com.colegio.util.ApiException;
import com.colegio.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * CU-08 paso 5: genera la estructura de un año lectivo (grados y secciones) a partir de la plantilla.
 * Todo ocurre en una sola transacción: o se crea completo o no se crea nada.
 */
public final class Estructura {

    private Estructura() {
    }

    public static String generarDesdePlantilla(long anioId) throws SQLException {
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                String mensaje = generar(c, anioId);
                c.commit();
                return mensaje;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static String generar(Connection c, long anioId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT cerrado FROM anios_lectivos WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, anioId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw ApiException.notFound("El año lectivo no existe");
                }
                if (rs.getBoolean(1)) {
                    throw ApiException.conflict("El año lectivo está cerrado: su estructura ya no se puede modificar");
                }
            }
        }

        List<Long> carreras = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM carreras WHERE activa = TRUE ORDER BY nombre");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                carreras.add(rs.getLong(1));
            }
        }

        int grados = 0;
        int secciones = 0;
        boolean sinCarreras = false;

        String sqlPlantilla = "SELECT p.nivel_id, n.orden, p.nombre, p.num_secciones, p.cupo_default "
                + "FROM plantilla_grados p JOIN niveles n ON n.id = p.nivel_id "
                + "WHERE p.activo = TRUE ORDER BY n.orden, p.nombre";
        try (PreparedStatement ps = c.prepareStatement(sqlPlantilla); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int nivel = rs.getInt(1);
                boolean diversificado = rs.getInt(2) == 4;
                String nombre = rs.getString(3);
                int num = rs.getInt(4);
                int cupo = rs.getInt(5);

                List<Long> destinos = diversificado ? carreras : Collections.<Long>singletonList(null);
                if (diversificado && carreras.isEmpty()) {
                    sinCarreras = true;
                    continue;
                }
                for (Long carrera : destinos) {
                    long gradoId = crearGradoSiNoExiste(c, anioId, nivel, carrera, nombre);
                    if (gradoId == 0) {
                        continue;
                    }
                    grados++;
                    for (int i = 0; i < num; i++) {
                        crearSeccion(c, gradoId, String.valueOf((char) ('A' + i)), cupo);
                        secciones++;
                    }
                }
            }
        }

        if (grados == 0) {
            return "No se creó nada: la estructura de ese año ya estaba generada"
                    + (sinCarreras ? " (Diversificado se omitió porque no hay carreras activas)." : ".");
        }
        return "Se crearon " + grados + " grado(s) y " + secciones + " sección(es) desde la plantilla. "
                + "Recuerda definir el currículo de cada grado (CU-12): sin currículo no se habilita para inscripciones."
                + (sinCarreras ? " Diversificado se omitió porque no hay carreras activas." : "");
    }

    /** Devuelve el id del grado creado, o 0 si ya existía. */
    private static long crearGradoSiNoExiste(Connection c, long anioId, int nivel, Long carrera, String nombre)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM grados WHERE anio_lectivo_id = ? "
                + "AND nivel_id = ? AND nombre = ? AND carrera_id <=> ?")) {
            ps.setLong(1, anioId);
            ps.setInt(2, nivel);
            ps.setString(3, nombre);
            asignarLargo(ps, 4, carrera);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getLong(1) > 0) {
                    return 0;
                }
            }
        }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO grados (anio_lectivo_id, nivel_id, carrera_id, nombre) "
                + "VALUES (?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, anioId);
            ps.setInt(2, nivel);
            asignarLargo(ps, 3, carrera);
            ps.setString(4, nombre);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private static void crearSeccion(Connection c, long gradoId, String nombre, int cupo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO secciones (grado_id, nombre, cupo_maximo) VALUES (?, ?, ?)")) {
            ps.setLong(1, gradoId);
            ps.setString(2, nombre);
            ps.setInt(3, cupo);
            ps.executeUpdate();
        }
    }

    private static void asignarLargo(PreparedStatement ps, int indice, Long valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.BIGINT);
        } else {
            ps.setLong(indice, valor);
        }
    }
}
