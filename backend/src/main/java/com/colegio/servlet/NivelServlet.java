package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;
import com.colegio.util.ApiException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Niveles del colegio (solo lectura): /api/niveles */
@WebServlet("/api/niveles/*")
public class NivelServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.NIVELES;
    }

    /** Los niveles son fijos: este servlet solo permite consultar. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        throw new ApiException(405, "Los niveles no se modifican");
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) {
        throw new ApiException(405, "Los niveles no se modifican");
    }
}
