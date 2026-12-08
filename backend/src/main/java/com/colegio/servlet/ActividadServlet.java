package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-14 Gestionar actividades extracurriculares: /api/actividades */
@WebServlet("/api/actividades/*")
public class ActividadServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.ACTIVIDADES;
    }
}
