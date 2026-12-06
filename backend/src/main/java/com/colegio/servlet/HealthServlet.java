package com.colegio.servlet;

import com.colegio.util.Db;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

/** GET /api/health: comprueba que la API y la conexión a MySQL están funcionando. */
@WebServlet("/api/health")
public class HealthServlet extends BaseServlet {

    @Override
    protected boolean isPublic(HttpServletRequest req) {
        return true;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("api", "ok");
        try (Connection c = Db.get()) {
            body.put("baseDeDatos", c.isValid(2) ? "ok" : "sin respuesta");
        } catch (Exception e) {
            body.put("baseDeDatos", "error: " + e.getMessage());
        }
        escribirJson(resp, 200, body);
    }
}
