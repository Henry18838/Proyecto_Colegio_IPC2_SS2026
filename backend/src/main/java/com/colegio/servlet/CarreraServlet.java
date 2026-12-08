package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-10 Gestionar carreras de Diversificado: /api/carreras */
@WebServlet("/api/carreras/*")
public class CarreraServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.CARRERAS;
    }
}
