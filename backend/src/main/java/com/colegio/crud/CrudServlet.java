package com.colegio.crud;

import com.colegio.servlet.BaseServlet;
import com.colegio.util.ApiException;
import com.google.gson.JsonObject;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Servlet REST genérico. Cada módulo solo indica su EntityDef:
 * GET /api/x?page=&size=&q=&activo=   lista paginada
 * GET /api/x/{id}                      un registro
 * POST /api/x                          crear
 * PUT /api/x/{id}                      modificar
 * PUT /api/x/{id}/estado {"activo":..} activar o desactivar
 * DELETE /api/x/{id}                  solo tablas de relación (quitable)
 * Los demás registros no se eliminan.
 */
public abstract class CrudServlet extends BaseServlet {

    private CrudService servicio;

    protected abstract EntityDef def();

    @Override
    public void init() {
        servicio = new CrudService(def());
    }

    protected CrudService servicio() {
        return servicio;
    }

    @Override
    protected String[] allowedRoles(HttpServletRequest req) {
        return "GET".equals(req.getMethod()) ? def().rolesLectura : def().rolesEscritura;
    }

    /** Acciones propias de un módulo (por ejemplo, activar un año). Devuelve true si la atendió. */
    protected boolean accionPut(long id, String accion, HttpServletRequest req, HttpServletResponse resp)
            throws IOException, SQLException {
        return false;
    }

    static class EstadoRequest {
        Boolean activo;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String[] seg = segmentos(req);
            if (seg.length == 0) {
                Map<String, String> filtros = new LinkedHashMap<>();
                for (String f : def().filtros) {
                    filtros.put(f, req.getParameter(f));
                }
                escribirJson(resp, 200, servicio.listar(req.getParameter("q"), filtros,
                        booleanParam(req, "activo"),
                        enteroParam(req, "page", 0, 0, 100000),
                        enteroParam(req, "size", 10, 1, 100)));
            } else if (seg.length == 1) {
                escribirJson(resp, 200, servicio.obtener(idDe(seg[0])));
            } else {
                throw ApiException.notFound("Ruta no encontrada");
            }
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (segmentos(req).length != 0) {
            throw ApiException.notFound("Ruta no encontrada");
        }
        JsonObject body = leerJson(req, JsonObject.class);
        try {
            escribirJson(resp, 201, servicio.crear(body));
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] seg = segmentos(req);
        if (seg.length == 0) {
            throw ApiException.notFound("Ruta no encontrada");
        }
        long id = idDe(seg[0]);
        try {
            if (seg.length == 1) {
                escribirJson(resp, 200, servicio.actualizar(id, leerJson(req, JsonObject.class)));
            } else if (seg.length == 2 && "estado".equals(seg[1])) {
                EstadoRequest r = leerJson(req, EstadoRequest.class);
                if (r.activo == null) {
                    throw ApiException.badRequest("Indica si el registro queda activo o inactivo");
                }
                escribirJson(resp, 200, servicio.cambiarEstado(id, r.activo));
            } else if (seg.length == 2 && accionPut(id, seg[1], req, resp)) {
                return;
            } else {
                throw ApiException.notFound("Ruta no encontrada");
            }
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Solo las tablas de relación (currículo, asignaciones) permiten quitar filas; el resto da 405.
        if (!def().quitable) {
            throw new ApiException(405, "Los registros no se eliminan; desactívalos para conservar el historial");
        }
        String[] seg = segmentos(req);
        if (seg.length != 1) {
            throw ApiException.notFound("Ruta no encontrada");
        }
        try {
            servicio.quitar(idDe(seg[0]));
            escribirJson(resp, 200, mensaje("Registro quitado"));
        } catch (SQLIntegrityConstraintViolationException e) {
            throw ApiException.conflict("No se puede quitar: ya tiene información registrada que depende de él");
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    /** Convierte errores de integridad de MySQL en un mensaje claro; el resto es error interno. */
    protected RuntimeException traducir(SQLException e) {
        if (e instanceof SQLIntegrityConstraintViolationException) {
            return ApiException.conflict(
                    "No se pudo guardar: hay un dato duplicado o una referencia a un registro que no existe");
        }
        return new IllegalStateException(e);
    }
}
