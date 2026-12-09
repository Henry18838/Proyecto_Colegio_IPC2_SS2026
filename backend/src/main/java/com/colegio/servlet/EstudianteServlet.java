package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-15 Gestionar estudiantes: /api/estudiantes (no se eliminan; cambian de estado). */
@WebServlet("/api/estudiantes/*")
public class EstudianteServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.ESTUDIANTES;
    }
}
