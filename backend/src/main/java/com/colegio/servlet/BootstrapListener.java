package com.colegio.servlet;

import com.colegio.dao.UsuarioDao;
import com.colegio.model.Roles;
import com.colegio.model.Usuario;
import com.colegio.service.AuthService;
import com.colegio.util.Config;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Garantiza que siempre exista al menos un Super Admin: si no hay ninguno, crea el inicial. */
@WebListener
public class BootstrapListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(BootstrapListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            UsuarioDao dao = new UsuarioDao();
            if (dao.countSuperAdminsActivos(0) > 0) {
                return;
            }
            Usuario u = new Usuario();
            u.setUsername(Config.get("admin.username", "superadmin"));
            u.setEmail(Config.get("admin.email", "superadmin@colegio.edu.gt"));
            u.setNombre(Config.get("admin.nombre", "Super Administrador"));
            u.setRol(Roles.SUPER_ADMIN);
            u.setActivo(true);
            u.setPasswordHash(AuthService.hash(Config.get("admin.password", "Admin123*")));
            if (dao.existeUsernameOCorreo(u.getUsername(), u.getEmail(), 0)) {
                LOG.warning("No hay Super Admin activo y el usuario '" + u.getUsername()
                        + "' ya existe pero está inactivo o con otro rol. Actívalo en la base de datos.");
                return;
            }
            dao.insert(u);
            LOG.info("Super Admin inicial creado: usuario '" + u.getUsername() + "'");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "No se pudo verificar el Super Admin inicial. "
                    + "¿Ejecutaste database/schema.sql y está MySQL en marcha?", e);
        }
    }
}
