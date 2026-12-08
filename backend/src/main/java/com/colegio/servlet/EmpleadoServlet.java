package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-06 Gestionar empleados: /api/empleados */
@WebServlet("/api/empleados/*")
public class EmpleadoServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.EMPLEADOS;
    }
}
