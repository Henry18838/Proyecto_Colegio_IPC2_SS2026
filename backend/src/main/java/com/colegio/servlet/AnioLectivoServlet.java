package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;
import com.colegio.crud.Estructura;
import com.colegio.util.ApiException;
import com.colegio.util.Db;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * CU-07 Gestionar años lectivos: /api/anios-lectivos
 * Además del CRUD genérico: PUT /api/anios-lectivos/{id}/activar deja activo solo ese año
 * y cierra el anterior (sus notas ya no se pueden modificar).
 * PUT /api/anios-lectivos/{id}/generar-estructura crea los grados y secciones desde la plantilla (CU-08).
 */
@WebServlet("/api/anios-lectivos/*")
public class AnioLectivoServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.ANIOS_LECTIVOS;
    }

    @Override
    protected boolean accionPut(long id, String accion, HttpServletRequest req, HttpServletResponse resp)
            throws IOException, SQLException {
        if ("activar".equals(accion)) {
            activar(id);
            escribirJson(resp, 200, servicio().obtener(id));
            return true;
        }
        if ("generar-estructura".equals(accion)) {
            escribirJson(resp, 200, mensaje(Estructura.generarDesdePlantilla(id)));
            return true;
        }
        return false;
    }

    private void activar(long id) throws SQLException {
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT cerrado FROM anios_lectivos WHERE id = ? FOR UPDATE")) {
                    ps.setLong(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw ApiException.notFound("El año lectivo no existe");
                        }
                        if (rs.getBoolean(1)) {
                            throw ApiException.conflict("El año lectivo está cerrado y no se puede reactivar");
                        }
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE anios_lectivos SET activo = FALSE, cerrado = TRUE WHERE activo = TRUE AND id <> ?")) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE anios_lectivos SET activo = TRUE WHERE id = ?")) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
