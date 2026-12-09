package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-13 Asignar maestros a cursos y secciones: /api/asignaciones */
@WebServlet("/api/asignaciones/*")
public class AsignacionServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.ASIGNACIONES;
    }
}
