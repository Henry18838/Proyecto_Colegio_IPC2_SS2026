package com.colegio.service;

import com.colegio.dao.UsuarioDao;
import com.colegio.model.AuthUser;
import com.colegio.model.Roles;
import com.colegio.model.Usuario;
import com.colegio.util.ApiException;
import com.colegio.util.PageResult;

import java.sql.SQLException;
import java.util.regex.Pattern;

/** Reglas de negocio de CU-04 (usuarios Admin/Super Admin) y CU-05 (usuarios operativos). */
public class UsuarioService {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UsuarioDao dao = new UsuarioDao();

    public PageResult<Usuario> listar(AuthUser actor, String q, String rol, Boolean activo,
                                      int page, int size) throws SQLException {
        // El Admin solo ve usuarios operativos; el Super Admin ve todos
        return dao.page(q, rol, activo,
                Roles.SUPER_ADMIN.equals(actor.getRol()) ? null : Roles.OPERATIVOS, page, size);
    }

    public Usuario obtener(AuthUser actor, long id) throws SQLException {
        Usuario u = dao.findById(id);
        if (u == null) {
            throw ApiException.notFound("El usuario no existe");
        }
        verificarPermisoSobre(actor, u.getRol());
        return u;
    }

    public Usuario crear(AuthUser actor, Usuario datos, String password) throws SQLException {
        validar(datos);
        verificarPermisoSobre(actor, datos.getRol());
        AuthService.validarPassword(password);
        if (dao.existeUsernameOCorreo(datos.getUsername(), datos.getEmail(), 0)) {
            throw ApiException.conflict("El usuario o el correo ya están registrados");
        }
        datos.setPasswordHash(AuthService.hash(password));
        datos.setActivo(true);
        long id = dao.insert(datos);
        return dao.findById(id);
    }

    public Usuario actualizar(AuthUser actor, long id, Usuario datos, String password) throws SQLException {
        Usuario actual = dao.findById(id);
        if (actual == null) {
            throw ApiException.notFound("El usuario no existe");
        }
        validar(datos);
        verificarPermisoSobre(actor, actual.getRol());
        verificarPermisoSobre(actor, datos.getRol());

        if (Roles.SUPER_ADMIN.equals(actual.getRol()) && actual.isActivo()
                && !Roles.SUPER_ADMIN.equals(datos.getRol())) {
            exigirOtroSuperAdmin(id);
        }
        if (dao.existeUsernameOCorreo(datos.getUsername(), datos.getEmail(), id)) {
            throw ApiException.conflict("El usuario o el correo ya están registrados");
        }
        datos.setId(id);
        if (password != null && !password.isEmpty()) {
            AuthService.validarPassword(password);
            datos.setPasswordHash(AuthService.hash(password));
        }
        dao.update(datos);
        return dao.findById(id);
    }

    /** Activa o desactiva. Los usuarios nunca se eliminan. */
    public Usuario cambiarEstado(AuthUser actor, long id, boolean activo) throws SQLException {
        Usuario actual = dao.findById(id);
        if (actual == null) {
            throw ApiException.notFound("El usuario no existe");
        }
        verificarPermisoSobre(actor, actual.getRol());
        if (!activo && Roles.SUPER_ADMIN.equals(actual.getRol()) && actual.isActivo()) {
            exigirOtroSuperAdmin(id);
        }
        dao.setActivo(id, activo);
        return dao.findById(id);
    }

    // ---------------- reglas ----------------

    /** Solo un Super Admin puede tocar a Admin y Super Admin (CU-04). */
    private void verificarPermisoSobre(AuthUser actor, String rolObjetivo) {
        if (Roles.ADMINISTRATIVOS.contains(rolObjetivo) && !Roles.SUPER_ADMIN.equals(actor.getRol())) {
            throw ApiException.forbidden("Solo un Super Admin puede gestionar usuarios Admin o Super Admin");
        }
    }

    /** Siempre debe quedar al menos un Super Admin activo. */
    private void exigirOtroSuperAdmin(long idExcluido) throws SQLException {
        if (dao.countSuperAdminsActivos(idExcluido) == 0) {
            throw ApiException.conflict(
                    "Debe existir al menos un Super Admin activo: no puedes desactivarlo ni cambiarle el rol");
        }
    }

    private void validar(Usuario u) {
        if (u == null) {
            throw ApiException.badRequest("Datos incompletos");
        }
        if (u.getUsername() == null || !USERNAME.matcher(u.getUsername().trim()).matches()) {
            throw ApiException.badRequest("El usuario debe tener de 3 a 50 caracteres (letras, números, . _ -)");
        }
        if (u.getEmail() == null || !EMAIL.matcher(u.getEmail().trim()).matches()) {
            throw ApiException.badRequest("El correo no tiene un formato válido");
        }
        if (u.getNombre() == null || u.getNombre().trim().isEmpty()) {
            throw ApiException.badRequest("El nombre es obligatorio");
        }
        if (u.getRol() == null || !Roles.esValido(u.getRol())) {
            throw ApiException.badRequest("El rol no es válido");
        }
        u.setUsername(u.getUsername().trim());
        u.setEmail(u.getEmail().trim().toLowerCase());
        u.setNombre(u.getNombre().trim());
    }
}
