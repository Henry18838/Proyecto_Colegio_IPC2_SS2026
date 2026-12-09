package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-12 Gestionar currículo de grado: /api/curriculo */
@WebServlet("/api/curriculo/*")
public class CurriculoServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.CURRICULO;
    }
}
