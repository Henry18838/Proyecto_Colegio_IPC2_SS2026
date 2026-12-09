package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-15 Encargados o padres del estudiante: /api/encargados */
@WebServlet("/api/encargados/*")
public class EncargadoServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.ENCARGADOS;
    }
}
