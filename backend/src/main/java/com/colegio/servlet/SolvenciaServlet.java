package com.colegio.servlet;

import com.colegio.finanzas.Solvencias;
import com.colegio.model.Roles;
import com.colegio.util.ApiException;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * CU-18 Generar solvencia.
 * GET  /api/solvencias?estudianteId=  historial de solvencias emitidas
 * GET  /api/solvencias/{id}           una solvencia (para reimprimirla)
 * POST /api/solvencias {estudianteId} emite la solvencia si no hay saldo exigible
 */
@WebServlet("/api/solvencias/*")
public class SolvenciaServlet extends BaseServlet {

    @Override
    protected String[] allowedRoles(HttpServletRequest req) {
        return "GET".equals(req.getMethod())
                ? new String[]{Roles.SECRETARIA, Roles.ADMIN, Roles.SUPER_ADMIN}
                : new String[]{Roles.SECRETARIA, Roles.SUPER_ADMIN};
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] seg = segmentos(req);
        try {
            if (seg.length == 0) {
                String est = req.getParameter("estudianteId");
                escribirJson(resp, 200, Solvencias.listar(est == null || est.isEmpty() ? null : idDe(est)));
            } else if (seg.length == 1) {
                escribirJson(resp, 200, Solvencias.obtener(idDe(seg[0])));
            } else {
                throw ApiException.notFound("Ruta no encontrada");
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (segmentos(req).length != 0) {
            throw ApiException.notFound("Ruta no encontrada");
        }
        JsonObject b = leerJson(req, JsonObject.class);
        JsonElement e = b.get("estudianteId");
        if (e == null || e.isJsonNull()) {
            throw ApiException.badRequest("Estudiante: este campo es obligatorio");
        }
        try {
            escribirJson(resp, 201, Solvencias.emitir(e.getAsBigDecimal().longValueExact(), authUser(req).getId()));
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        } catch (ArithmeticException | NumberFormatException | UnsupportedOperationException ex) {
            throw ApiException.badRequest("Estudiante: el valor no tiene un formato válido");
        }
    }
}
