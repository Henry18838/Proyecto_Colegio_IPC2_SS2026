package com.colegio.servlet;

import com.colegio.dao.UsuarioDao;
import com.colegio.model.AuthUser;
import com.colegio.model.Usuario;
import com.colegio.util.ApiException;
import com.colegio.util.Config;
import com.colegio.util.GsonUtil;
import com.colegio.util.JwtUtil;
import com.google.gson.JsonSyntaxException;
import io.jsonwebtoken.JwtException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Base de todos los servlets REST: CORS (se escribe aquí, no en un @WebFilter), preflight OPTIONS,
 * autenticación por JWT, autorización por rol y respuesta uniforme de errores en JSON.
 */
public abstract class BaseServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(BaseServlet.class.getName());
    protected static final String ATTR_AUTH = "authUser";

    private final UsuarioDao usuarioDao = new UsuarioDao();

    /** Rutas públicas (sin token). Por defecto ninguna. */
    protected boolean isPublic(HttpServletRequest req) {
        return false;
    }

    /** Roles permitidos. Vacío = cualquier usuario autenticado. */
    protected String[] allowedRoles(HttpServletRequest req) {
        return new String[0];
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        aplicarCors(resp);
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json");

        try {
            if (!isPublic(req)) {
                AuthUser user = autenticar(req);
                req.setAttribute(ATTR_AUTH, user);
                String[] roles = allowedRoles(req);
                if (roles.length > 0 && !Arrays.asList(roles).contains(user.getRol())) {
                    throw ApiException.forbidden("No tienes permiso para realizar esta acción");
                }
            }
            super.service(req, resp);
        } catch (ApiException e) {
            escribirError(resp, e.getStatus(), e.getMessage());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error en " + req.getMethod() + " " + req.getRequestURI(), e);
            escribirError(resp, 500, "Ocurrió un error interno en el servidor");
        }
    }

    private void aplicarCors(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", Config.get("cors.origin", "http://localhost:4200"));
        resp.setHeader("Vary", "Origin");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type");
        resp.setHeader("Access-Control-Expose-Headers", "Content-Disposition");
        resp.setHeader("Access-Control-Max-Age", "3600");
    }

    /** Valida el JWT y confirma en BD que el usuario sigue activo (toma el rol actual de la BD). */
    private AuthUser autenticar(HttpServletRequest req) {
        String header = req.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw ApiException.unauthorized("Debes iniciar sesión");
        }
        try {
            AuthUser fromToken = JwtUtil.parse(header.substring(7).trim());
            Usuario u = usuarioDao.findById(fromToken.getId());
            if (u == null || !u.isActivo()) {
                throw ApiException.unauthorized("Tu sesión ya no es válida");
            }
            return new AuthUser(u.getId(), u.getUsername(), u.getRol());
        } catch (JwtException | IllegalArgumentException e) {
            throw ApiException.unauthorized("Tu sesión expiró. Inicia sesión de nuevo");
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---------------- utilidades para los servlets ----------------

    protected AuthUser authUser(HttpServletRequest req) {
        return (AuthUser) req.getAttribute(ATTR_AUTH);
    }

    protected <T> T leerJson(HttpServletRequest req, Class<T> tipo) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        if (sb.toString().trim().isEmpty()) {
            throw ApiException.badRequest("La petición no trae datos");
        }
        try {
            T obj = GsonUtil.gson().fromJson(sb.toString(), tipo);
            if (obj == null) {
                throw ApiException.badRequest("La petición no trae datos");
            }
            return obj;
        } catch (JsonSyntaxException e) {
            throw ApiException.badRequest("El formato de los datos no es válido");
        }
    }

    protected void escribirJson(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(GsonUtil.gson().toJson(body));
    }

    protected void escribirError(HttpServletResponse resp, int status, String mensaje) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("mensaje", mensaje);
        escribirJson(resp, status, body);
    }

    protected Map<String, Object> mensaje(String texto) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mensaje", texto);
        return body;
    }

    /** Segmentos de la ruta después del patrón del servlet: "/12/estado" -> ["12", "estado"]. */
    protected String[] segmentos(HttpServletRequest req) {
        String info = req.getPathInfo();
        if (info == null || info.equals("/")) {
            return new String[0];
        }
        return info.substring(1).split("/");
    }

    protected long idDe(String segmento) {
        try {
            return Long.parseLong(segmento);
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("El identificador no es válido");
        }
    }

    protected int enteroParam(HttpServletRequest req, String nombre, int porDefecto, int min, int max) {
        String v = req.getParameter(nombre);
        if (v == null || v.isEmpty()) {
            return porDefecto;
        }
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(v)));
        } catch (NumberFormatException e) {
            return porDefecto;
        }
    }

    protected Boolean booleanParam(HttpServletRequest req, String nombre) {
        String v = req.getParameter(nombre);
        if (v == null || v.isEmpty()) {
            return null;
        }
        return Boolean.valueOf(v);
    }
}
