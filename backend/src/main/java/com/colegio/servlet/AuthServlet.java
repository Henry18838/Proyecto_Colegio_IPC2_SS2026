package com.colegio.servlet;

import com.colegio.dao.UsuarioDao;
import com.colegio.model.Usuario;
import com.colegio.service.AuthService;
import com.colegio.util.ApiException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * POST /api/auth/login | /forgot | /reset | /logout   GET /api/auth/me
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends BaseServlet {

    private final AuthService auth = new AuthService();
    private final UsuarioDao usuarios = new UsuarioDao();

    @Override
    protected boolean isPublic(HttpServletRequest req) {
        String info = req.getPathInfo();
        return "/login".equals(info) || "/forgot".equals(info) || "/reset".equals(info);
    }

    static class LoginRequest {
        String username;
        String password;
    }

    static class ForgotRequest {
        String identifier;
    }

    static class ResetRequest {
        String token;
        String password;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String accion = req.getPathInfo() == null ? "" : req.getPathInfo();
        try {
            switch (accion) {
                case "/login": {
                    LoginRequest r = leerJson(req, LoginRequest.class);
                    escribirJson(resp, 200, auth.login(r.username, r.password));
                    break;
                }
                case "/forgot": {
                    ForgotRequest r = leerJson(req, ForgotRequest.class);
                    escribirJson(resp, 200, auth.olvidoContrasena(r.identifier));
                    break;
                }
                case "/reset": {
                    ResetRequest r = leerJson(req, ResetRequest.class);
                    auth.restablecer(r.token, r.password);
                    escribirJson(resp, 200, mensaje("Contraseña actualizada. Ya puedes iniciar sesión"));
                    break;
                }
                case "/logout":
                    // El token es sin estado: el cliente lo descarta. Aquí solo se confirma.
                    escribirJson(resp, 200, mensaje("Sesión cerrada"));
                    break;
                default:
                    throw ApiException.notFound("Ruta no encontrada");
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!"/me".equals(req.getPathInfo())) {
            throw ApiException.notFound("Ruta no encontrada");
        }
        try {
            Usuario u = usuarios.findById(authUser(req).getId());
            escribirJson(resp, 200, u);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
