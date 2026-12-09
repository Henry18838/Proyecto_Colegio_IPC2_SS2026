package com.colegio.servlet;

import com.colegio.crud.CrudDao;
import com.colegio.crud.CrudService;
import com.colegio.crud.Entities;
import com.colegio.model.Roles;
import com.colegio.util.ApiException;
import com.colegio.util.Db;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CU-17 Consultar expediente: GET /api/expediente/{estudianteId}
 * Devuelve en una sola respuesta los datos personales y médicos, los encargados, las inscripciones
 * por ciclo, los pagos y el resumen de notas. Es solo consulta.
 */
@WebServlet("/api/expediente/*")
public class ExpedienteServlet extends BaseServlet {

    private final CrudService estudiantes = new CrudService(Entities.ESTUDIANTES);
    private final CrudDao encargados = new CrudDao(Entities.ENCARGADOS);
    private final CrudDao inscripciones = new CrudDao(Entities.INSCRIPCIONES);

    @Override
    protected String[] allowedRoles(HttpServletRequest req) {
        return new String[]{Roles.SECRETARIA, Roles.ADMIN, Roles.SUPER_ADMIN};
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] seg = segmentos(req);
        if (seg.length != 1) {
            throw ApiException.notFound("Ruta no encontrada");
        }
        long id = idDe(seg[0]);
        try {
            Map<String, Object> expediente = new LinkedHashMap<>();
            expediente.put("estudiante", estudiantes.obtener(id));

            Map<String, String> porEstudiante = Collections.singletonMap("estudianteId", String.valueOf(id));
            expediente.put("encargados", encargados.page(null, porEstudiante, null, 0, 100).getItems());
            expediente.put("inscripciones", inscripciones.page(null, porEstudiante, null, 0, 100).getItems());

            expediente.put("pagos", filas("SELECT p.id, p.concepto, p.mes, p.monto, p.fecha_pago AS fechaPago, "
                    + "a.nombre AS actividad FROM pagos p LEFT JOIN actividades_colegio a ON a.id = p.actividad_id "
                    + "WHERE p.estudiante_id = ? ORDER BY p.fecha_pago DESC, p.id DESC", id));

            expediente.put("notas", filas("SELECT al.nombre AS anio, cu.nombre AS curso, SUM(n.nota) AS puntos, "
                    + "SUM(az.punteo_maximo) AS maximo, COUNT(*) AS actividades FROM notas n "
                    + "JOIN actividades_zona az ON az.id = n.actividad_id "
                    + "JOIN asignaciones a ON a.id = az.asignacion_id JOIN cursos cu ON cu.id = a.curso_id "
                    + "JOIN secciones s ON s.id = a.seccion_id JOIN grados g ON g.id = s.grado_id "
                    + "JOIN anios_lectivos al ON al.id = g.anio_lectivo_id WHERE n.estudiante_id = ? "
                    + "GROUP BY al.id, al.nombre, cu.id, cu.nombre ORDER BY al.fecha_inicio DESC, cu.nombre", id));

            escribirJson(resp, 200, expediente);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Ejecuta una consulta y devuelve cada fila como un mapa columna -> valor. */
    private List<Map<String, Object>> filas(String sql, long id) throws SQLException {
        List<Map<String, Object>> lista = new ArrayList<>();
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                while (rs.next()) {
                    Map<String, Object> fila = new LinkedHashMap<>();
                    for (int i = 1; i <= md.getColumnCount(); i++) {
                        Object v = rs.getObject(i);
                        if (v instanceof java.sql.Date) {
                            v = ((java.sql.Date) v).toLocalDate();
                        }
                        fila.put(md.getColumnLabel(i), v);
                    }
                    lista.add(fila);
                }
            }
        }
        return lista;
    }
}
