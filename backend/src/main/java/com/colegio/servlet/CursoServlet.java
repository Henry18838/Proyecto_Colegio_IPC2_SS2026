package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-11 Gestionar catálogo de cursos: /api/cursos */
@WebServlet("/api/cursos/*")
public class CursoServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.CURSOS;
    }
}
