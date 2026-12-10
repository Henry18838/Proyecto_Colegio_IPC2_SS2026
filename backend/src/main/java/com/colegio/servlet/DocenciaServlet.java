package com.colegio.servlet;

import com.colegio.docencia.Asistencia;
import com.colegio.docencia.Docencia;
import com.colegio.docencia.Notas;
import com.colegio.docencia.Zona;
import com.colegio.model.Roles;
import com.colegio.util.ApiException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Módulo de docencia, solo para el rol Maestro y solo sobre sus propias asignaciones.
 * GET  /api/docencia/mis-cursos                         CU-21 cursos y secciones del maestro
 * GET  /api/docencia/asignaciones/{id}/nomina           CU-21 nómina paginada
 * GET  /api/docencia/asignaciones/{id}/asistencia?fecha=  CU-22 nómina del día
 * PUT  /api/docencia/asignaciones/{id}/asistencia       CU-22 guarda la asistencia
 * GET  /api/docencia/asignaciones/{id}/zona             CU-23 actividades y ponderaciones
 * PUT  /api/docencia/asignaciones/{id}/zona             CU-23 guarda la zona (suma 100)
 * GET  /api/docencia/asignaciones/{id}/notas            CU-24 matriz de notas y notas finales
 * PUT  /api/docencia/asignaciones/{id}/notas            CU-24 guarda las notas de una actividad
 */
@WebServlet("/api/docencia/*")
public class DocenciaServlet extends BaseServlet {

    static class AsistenciaReq {
        String fecha;
        List<Asistencia.Registro> registros;
    }

    static class ZonaReq {
        List<Zona.Actividad> actividades;
        Boolean confirmar;
    }

    static class NotasReq {
        Long actividadId;
        List<Notas.Nota> notas;
    }

    @Override
    protected String[] allowedRoles(HttpServletRequest req) {
        return new String[]{Roles.MAESTRO};
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] seg = segmentos(req);
        long usuario = authUser(req).getId();
        try {
            if (seg.length == 1 && "mis-cursos".equals(seg[0])) {
                escribirJson(resp, 200, Docencia.misCursos(usuario));
            } else if (seg.length == 3 && "asignaciones".equals(seg[0])) {
                long id = idDe(seg[1]);
                switch (seg[2]) {
                    case "nomina":
                        escribirJson(resp, 200, Docencia.nomina(id, usuario,
                                enteroParam(req, "page", 0, 0, 100000), enteroParam(req, "size", 10, 1, 100)));
                        break;
                    case "asistencia":
                        escribirJson(resp, 200, Asistencia.consultar(id, usuario, req.getParameter("fecha")));
                        break;
                    case "zona":
                        escribirJson(resp, 200, Zona.consultar(id, usuario));
                        break;
                    case "notas":
                        escribirJson(resp, 200, Notas.consultar(id, usuario));
                        break;
                    default:
                        throw ApiException.notFound("Ruta no encontrada");
                }
            } else {
                throw ApiException.notFound("Ruta no encontrada");
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] seg = segmentos(req);
        if (seg.length != 3 || !"asignaciones".equals(seg[0])) {
            throw ApiException.notFound("Ruta no encontrada");
        }
        long id = idDe(seg[1]);
        long usuario = authUser(req).getId();
        try {
            switch (seg[2]) {
                case "asistencia": {
                    AsistenciaReq b = leerJson(req, AsistenciaReq.class);
                    Asistencia.guardar(id, usuario, b.fecha, b.registros);
                    escribirJson(resp, 200, Asistencia.consultar(id, usuario, b.fecha));
                    break;
                }
                case "zona": {
                    ZonaReq b = leerJson(req, ZonaReq.class);
                    escribirJson(resp, 200, Zona.guardar(id, usuario, b.actividades, Boolean.TRUE.equals(b.confirmar)));
                    break;
                }
                case "notas": {
                    NotasReq b = leerJson(req, NotasReq.class);
                    escribirJson(resp, 200, Notas.guardar(id, usuario, b.actividadId, b.notas));
                    break;
                }
                default:
                    throw ApiException.notFound("Ruta no encontrada");
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
