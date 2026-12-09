package com.colegio.crud;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Describe una entidad (tabla) para el CRUD genérico: sus columnas, quién puede leerla o
 * modificarla y una regla de negocio opcional (hook) que se ejecuta antes de guardar.
 */
public class EntityDef {

    /** Regla de negocio extra. Lanza ApiException si los datos no son válidos. */
    public interface Hook {
        void validar(Map<String, Object> datos, Long id) throws SQLException;
    }

    /** Regla que se ejecuta antes de activar o desactivar un registro. */
    public interface HookEstado {
        void validar(long id, boolean activo) throws SQLException;
    }

    /** Regla que se ejecuta antes de quitar un registro de una tabla de relación. */
    public interface HookQuitar {
        void validar(long id) throws SQLException;
    }

    public final String tabla;
    public final List<Col> columnas = new ArrayList<>();
    public final List<String> filtros = new ArrayList<>();
    public final List<String> aliasExtra = new ArrayList<>();
    /** Filtros cuya condición es una expresión SQL propia (clave JSON -> condición con un ?). */
    public final Map<String, String> filtrosSql = new LinkedHashMap<>();

    public String columnaActivo;
    public String[] rolesLectura = new String[0];
    public String[] rolesEscritura = new String[0];
    public String extraSelect = "";
    public String joins = "";
    public String orden = "t.id DESC";
    public Hook hook;
    public HookEstado hookEstado;
    public HookQuitar hookQuitar;
    /** true solo en tablas de relación (currículo, asignaciones): permite quitar la fila. */
    public boolean quitable;

    public EntityDef(String tabla) {
        this.tabla = tabla;
    }

    public EntityDef col(Col c) {
        columnas.add(c);
        return this;
    }

    /** Nombre de la columna booleana que marca si el registro está activo (nunca se eliminan). */
    public EntityDef activo(String columna) {
        this.columnaActivo = columna;
        return this;
    }

    /** Claves JSON por las que se puede filtrar con igualdad (?puesto=MAESTRO). */
    public EntityDef filtro(String... claves) {
        for (String k : claves) {
            filtros.add(k);
        }
        return this;
    }

    /** Roles que pueden consultar. Vacío = cualquier usuario con sesión. */
    public EntityDef leen(String... roles) {
        this.rolesLectura = roles;
        return this;
    }

    /** Roles que pueden crear, modificar y cambiar estado. */
    public EntityDef escriben(String... roles) {
        this.rolesEscritura = roles;
        return this;
    }

    /** Filtro con condición SQL propia, por ejemplo "t.grado_id = (SELECT ... WHERE id = ?)". */
    public EntityDef filtroSql(String clave, String condicion) {
        filtros.add(clave);
        filtrosSql.put(clave, condicion);
        return this;
    }

    public EntityDef hookEstado(HookEstado h) {
        this.hookEstado = h;
        return this;
    }

    /** Permite quitar filas (DELETE). Solo para tablas de relación sin historial propio. */
    public EntityDef quitable(HookQuitar h) {
        this.quitable = true;
        this.hookQuitar = h;
        return this;
    }

    public EntityDef hook(Hook h) {
        this.hook = h;
        return this;
    }

    public EntityDef orden(String sql) {
        this.orden = sql;
        return this;
    }

    /** Agrega un JOIN y una columna calculada al listado (solo lectura). */
    public EntityDef extra(String joinSql, String expresion, String alias) {
        if (joinSql != null && !joinSql.isEmpty() && !joins.contains(joinSql)) {
            joins = joins + " " + joinSql;
        }
        extraSelect = extraSelect + (extraSelect.isEmpty() ? "" : ", ") + expresion + " AS `" + alias + "`";
        aliasExtra.add(alias);
        return this;
    }

    public Col buscarPorJson(String json) {
        for (Col c : columnas) {
            if (c.json.equals(json)) {
                return c;
            }
        }
        return null;
    }
}
