package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;
import com.colegio.crud.Inscripciones;
import com.colegio.util.ApiException;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/**
 * CU-16 Inscribir estudiante: /api/inscripciones
 * GET lista las inscripciones; POST {estudianteId, seccionId} inscribe en el año activo.
 * El año, la fecha y la secretaria no los manda el cliente: los pone el servidor.
 */
@WebServlet("/api/inscripciones/*")
public class InscripcionServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.INSCRIPCIONES;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonObject body = leerJson(req, JsonObject.class);
        long estudianteId = idObligatorio(body, "estudianteId", "Estudiante");
        long seccionId = idObligatorio(body, "seccionId", "Sección");
        try {
            long id = Inscripciones.inscribir(estudianteId, seccionId, authUser(req).getId());
            escribirJson(resp, 201, servicio().obtener(id));
        } catch (SQLIntegrityConstraintViolationException e) {
            throw ApiException.conflict("El estudiante ya está inscrito en el ciclo activo");
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) {
        throw new ApiException(405, "Las inscripciones no se modifican");
    }

    private long idObligatorio(JsonObject body, String clave, String etiqueta) {
        JsonElement e = body.get(clave);
        if (e == null || e.isJsonNull() || !e.isJsonPrimitive()) {
            throw ApiException.badRequest(etiqueta + ": este campo es obligatorio");
        }
        try {
            return e.getAsBigDecimal().longValueExact();
        } catch (RuntimeException ex) {
            throw ApiException.badRequest(etiqueta + ": el valor no tiene un formato válido");
        }
    }
}
