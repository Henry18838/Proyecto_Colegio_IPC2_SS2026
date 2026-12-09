package com.colegio.servlet;

import com.colegio.finanzas.Comprobantes;
import com.colegio.finanzas.Pagos;
import com.colegio.model.Roles;
import com.colegio.util.ApiException;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pagos y comprobantes.
 * POST /api/pagos                  CU-19 registra un pago (la secretaria y la fecha las pone el servidor)
 * POST /api/pagos/{id}/comprobante CU-20 emite el comprobante, o devuelve el ya emitido (reimpresión)
 * Los pagos no se modifican ni se eliminan.
 */
@WebServlet("/api/pagos/*")
public class PagoServlet extends BaseServlet {

    @Override
    protected String[] allowedRoles(HttpServletRequest req) {
        return new String[]{Roles.SECRETARIA, Roles.SUPER_ADMIN};
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] seg = segmentos(req);
        try {
            if (seg.length == 0) {
                registrar(req, resp);
            } else if (seg.length == 2 && "comprobante".equals(seg[1])) {
                escribirJson(resp, 200, Comprobantes.emitir(idDe(seg[0]), authUser(req).getId()));
            } else {
                throw ApiException.notFound("Ruta no encontrada");
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private void registrar(HttpServletRequest req, HttpServletResponse resp) throws IOException, SQLException {
        JsonObject b = leerJson(req, JsonObject.class);
        long estudianteId = largo(b, "estudianteId", "Estudiante", true);
        Long actividadId = largo(b, "actividadId", "Actividad", false) == 0 ? null : largo(b, "actividadId", "Actividad", false);
        long mes = largo(b, "mes", "Mes", false);
        BigDecimal monto = null;
        JsonElement m = b.get("monto");
        if (m != null && !m.isJsonNull()) {
            try {
                monto = m.getAsBigDecimal();
            } catch (RuntimeException e) {
                throw ApiException.badRequest("Monto: el valor no tiene un formato válido");
            }
        }
        JsonElement c = b.get("concepto");
        JsonElement o = b.get("observaciones");
        long id = Pagos.registrar(estudianteId,
                c == null || c.isJsonNull() ? null : c.getAsString(),
                mes == 0 ? null : (int) mes, actividadId, monto,
                o == null || o.isJsonNull() ? null : o.getAsString(),
                authUser(req).getId());
        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("id", id);
        resultado.put("mensaje", "Pago registrado");
        escribirJson(resp, 201, resultado);
    }

    /** Lee un número entero del JSON. Si falta y no es obligatorio devuelve 0. */
    private long largo(JsonObject b, String clave, String etiqueta, boolean obligatorio) {
        JsonElement e = b.get(clave);
        if (e == null || e.isJsonNull() || (e.isJsonPrimitive() && e.getAsString().trim().isEmpty())) {
            if (obligatorio) {
                throw ApiException.badRequest(etiqueta + ": este campo es obligatorio");
            }
            return 0;
        }
        try {
            return e.getAsBigDecimal().longValueExact();
        } catch (RuntimeException ex) {
            throw ApiException.badRequest(etiqueta + ": el valor no tiene un formato válido");
        }
    }
}
