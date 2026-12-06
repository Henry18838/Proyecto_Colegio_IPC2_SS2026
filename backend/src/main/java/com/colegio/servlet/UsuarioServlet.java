package com.colegio.servlet;

import com.colegio.model.Roles;
import com.colegio.model.Usuario;
import com.colegio.service.UsuarioService;
import com.colegio.util.ApiException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * CU-04 y CU-05.
 * GET  /api/usuarios?page=0&size=10&q=&rol=&activo=   lista paginada
 * GET  /api/usuarios/{id}
 * POST /api/usuarios
 * PUT  /api/usuarios/{id}
 * PUT  /api/usuarios/{id}/estado   {"activo": true|false}
 * Los usuarios no se eliminan.
 */
@WebServlet("/api/usuarios/*")
public class UsuarioServlet extends BaseServlet {

    private final UsuarioService service = new UsuarioService();

    @Override
    protected String[] allowedRoles(HttpServletRequest req) {
        return new String[]{Roles.SUPER_ADMIN, Roles.ADMIN};
    }

    static class UsuarioRequest {
        String username;
        String email;
        String nombre;
        String rol;
        String password;
    }

    static class EstadoRequest {
        Boolean activo;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] seg = segmentos(req);
        try {
            if (seg.length == 0) {
                int page = enteroParam(req, "page", 0, 0, 100000);
                int size = enteroParam(req, "size", 10, 1, 100);
                escribirJson(resp, 200, service.listar(authUser(req), req.getParameter("q"),
                        req.getParameter("rol"), booleanParam(req, "activo"), page, size));
            } else {
                escribirJson(resp, 200, service.obtener(authUser(req), idDe(seg[0])));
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
        UsuarioRequest r = leerJson(req, UsuarioRequest.class);
        try {
            Usuario creado = service.crear(authUser(req), aUsuario(r), r.password);
            escribirJson(resp, 201, creado);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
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
            if (seg.length == 2 && "estado".equals(seg[1])) {
                EstadoRequest e = leerJson(req, EstadoRequest.class);
                if (e.activo == null) {
                    throw ApiException.badRequest("Indica si el usuario queda activo o inactivo");
                }
                escribirJson(resp, 200, service.cambiarEstado(authUser(req), id, e.activo));
            } else if (seg.length == 1) {
                UsuarioRequest r = leerJson(req, UsuarioRequest.class);
                escribirJson(resp, 200, service.actualizar(authUser(req), id, aUsuario(r), r.password));
            } else {
                throw ApiException.notFound("Ruta no encontrada");
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        throw new ApiException(405, "Los usuarios no se eliminan; desactívalos para conservar el historial");
    }

    private Usuario aUsuario(UsuarioRequest r) {
        Usuario u = new Usuario();
        u.setUsername(r.username);
        u.setEmail(r.email);
        u.setNombre(r.nombre);
        u.setRol(r.rol);
        return u;
    }
}
