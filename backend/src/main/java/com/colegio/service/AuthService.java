package com.colegio.service;

import com.colegio.dao.PasswordResetDao;
import com.colegio.dao.UsuarioDao;
import com.colegio.model.Usuario;
import com.colegio.util.ApiException;
import com.colegio.util.Config;
import com.colegio.util.JwtUtil;
import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class AuthService {

    public static final int PASSWORD_MIN = 8;
    private static final int MINUTOS_TOKEN = 30;

    private final UsuarioDao usuarios = new UsuarioDao();
    private final PasswordResetDao resets = new PasswordResetDao();
    private final MailService mail = new MailService();

    public Map<String, Object> login(String identifier, String password) throws SQLException {
        if (identifier == null || identifier.trim().isEmpty() || password == null || password.isEmpty()) {
            throw ApiException.badRequest("Ingresa tu usuario y tu contraseña");
        }
        Usuario u = usuarios.findByUsernameOrEmail(identifier.trim());
        // Mismo mensaje para usuario inexistente y contraseña errónea (no revela cuál falló)
        if (u == null || !BCrypt.checkpw(password, u.getPasswordHash())) {
            throw ApiException.unauthorized("Usuario o contraseña incorrectos");
        }
        if (!u.isActivo()) {
            throw ApiException.forbidden("Tu cuenta está inactiva. Contacta al administrador");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("token", JwtUtil.create(u.getId(), u.getUsername(), u.getRol()));
        out.put("usuario", u);
        return out;
    }

    /** Siempre responde lo mismo para no revelar qué cuentas existen. */
    public Map<String, Object> olvidoContrasena(String identifier) throws SQLException {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("mensaje", "Si la cuenta existe, enviaremos un enlace para restablecer la contraseña");

        if (identifier == null || identifier.trim().isEmpty()) {
            throw ApiException.badRequest("Ingresa tu usuario o correo");
        }
        Usuario u = usuarios.findByUsernameOrEmail(identifier.trim());
        if (u == null || !u.isActivo()) {
            return out;
        }

        String token = generarToken();
        resets.crear(u.getId(), sha256(token), LocalDateTime.now().plusMinutes(MINUTOS_TOKEN));
        String enlace = Config.get("frontend.url", "http://localhost:4200") + "/restablecer?token=" + token;

        String texto = "Hola " + u.getNombre() + ",\n\n"
                + "Recibimos una solicitud para restablecer tu contraseña. Usa este enlace "
                + "(vence en " + MINUTOS_TOKEN + " minutos y solo sirve una vez):\n\n" + enlace + "\n\n"
                + "Si no fuiste tú, ignora este mensaje.";
        mail.enviar(u.getEmail(), "Restablecer contraseña - Sistema de Gestión Escolar", texto);

        if (Config.getBoolean("devMode")) {
            out.put("devLink", enlace);
        }
        return out;
    }

    public void restablecer(String token, String nuevaPassword) throws SQLException {
        if (token == null || token.trim().isEmpty()) {
            throw ApiException.badRequest("El enlace es inválido o ya venció");
        }
        validarPassword(nuevaPassword);
        boolean ok = resets.consumir(sha256(token.trim()), hash(nuevaPassword));
        if (!ok) {
            throw ApiException.badRequest("El enlace es inválido o ya venció. Solicita uno nuevo");
        }
    }

    public static void validarPassword(String password) {
        if (password == null || password.length() < PASSWORD_MIN) {
            throw ApiException.badRequest("La contraseña debe tener al menos " + PASSWORD_MIN + " caracteres");
        }
    }

    public static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(10));
    }

    private static String generarToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return toHex(bytes);
    }

    private static String sha256(String texto) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return toHex(md.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
