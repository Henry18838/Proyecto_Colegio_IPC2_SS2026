package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-09 Gestionar secciones: /api/secciones */
@WebServlet("/api/secciones/*")
public class SeccionServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.SECCIONES;
    }
}
