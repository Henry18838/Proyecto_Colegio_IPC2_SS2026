package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-09 Gestionar grados: /api/grados */
@WebServlet("/api/grados/*")
public class GradoServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.GRADOS;
    }
}
