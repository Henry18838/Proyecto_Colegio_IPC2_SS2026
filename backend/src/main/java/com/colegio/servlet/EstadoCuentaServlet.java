package com.colegio.servlet;

import com.colegio.finanzas.EstadoCuenta;
import com.colegio.model.Roles;
import com.colegio.util.ApiException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/** CU-19 paso 2: GET /api/estado-cuenta/{estudianteId} con pagos realizados y pendientes. */
@WebServlet("/api/estado-cuenta/*")
public class EstadoCuentaServlet extends BaseServlet {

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
        try {
            escribirJson(resp, 200, EstadoCuenta.de(idDe(seg[0])));
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
