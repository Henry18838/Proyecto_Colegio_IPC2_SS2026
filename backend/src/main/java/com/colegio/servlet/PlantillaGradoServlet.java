package com.colegio.servlet;

import com.colegio.crud.CrudServlet;
import com.colegio.crud.EntityDef;
import com.colegio.crud.Entities;

import javax.servlet.annotation.WebServlet;

/** CU-08 Configurar grados por defecto: /api/plantilla-grados */
@WebServlet("/api/plantilla-grados/*")
public class PlantillaGradoServlet extends CrudServlet {

    @Override
    protected EntityDef def() {
        return Entities.PLANTILLA_GRADOS;
    }
}
