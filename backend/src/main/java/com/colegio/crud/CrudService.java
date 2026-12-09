package com.colegio.crud;

import com.colegio.util.ApiException;
import com.colegio.util.PageResult;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Validación y reglas comunes de los CRUD: obligatorios, formatos, únicos y hook de la entidad. */
public class CrudService {

    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final EntityDef def;
    private final CrudDao dao;

    public CrudService(EntityDef def) {
        this.def = def;
        this.dao = new CrudDao(def);
    }

    public PageResult<Map<String, Object>> listar(String q, Map<String, String> filtros, Boolean activo,
                                                  int page, int size) throws SQLException {
        return dao.page(q, filtros, activo, page, size);
    }

    public Map<String, Object> obtener(long id) throws SQLException {
        Map<String, Object> fila = dao.find(id);
        if (fila == null) {
            throw ApiException.notFound("No se encontró el registro solicitado");
        }
        return fila;
    }

    public Map<String, Object> crear(JsonObject body) throws SQLException {
        Map<String, Object> datos = validar(body, null);
        long id = dao.insert(datos);
        return dao.find(id);
    }

    public Map<String, Object> actualizar(long id, JsonObject body) throws SQLException {
        obtener(id);
        Map<String, Object> datos = validar(body, id);
        dao.update(id, datos);
        return dao.find(id);
    }

    /** Activa o desactiva. Los registros nunca se eliminan. */
    public Map<String, Object> cambiarEstado(long id, boolean activo) throws SQLException {
        if (def.columnaActivo == null) {
            throw ApiException.notFound("Ruta no encontrada");
        }
        obtener(id);
        if (def.hookEstado != null) {
            def.hookEstado.validar(id, activo);
        }
        dao.setActivo(id, activo);
        return dao.find(id);
    }

    /** Quita una fila de una tabla de relación (currículo, asignaciones). El resto de entidades no se eliminan. */
    public void quitar(long id) throws SQLException {
        if (!def.quitable) {
            throw new ApiException(405, "Los registros no se eliminan; desactívalos para conservar el historial");
        }
        obtener(id);
        if (def.hookQuitar != null) {
            def.hookQuitar.validar(id);
        }
        dao.delete(id);
    }

    // ---------------- validación ----------------

    private Map<String, Object> validar(JsonObject body, Long id) throws SQLException {
        Map<String, Object> datos = new LinkedHashMap<>();
        for (Col c : def.columnas) {
            if (c.soloLectura) {
                continue;
            }
            JsonElement e = body.get(c.json);
            boolean vacio = e == null || e.isJsonNull()
                    || (e.isJsonPrimitive() && e.getAsString().trim().isEmpty());
            if (vacio) {
                if (c.requerido) {
                    throw ApiException.badRequest(c.etiqueta + ": este campo es obligatorio");
                }
                datos.put(c.json, null);
                continue;
            }
            Object valor = convertir(c, e);
            if (c.unico && dao.existeUnico(c, valor, id == null ? 0 : id)) {
                throw ApiException.conflict(c.etiqueta + ": ya está registrado");
            }
            datos.put(c.json, valor);
        }
        if (def.hook != null) {
            def.hook.validar(datos, id);
        }
        return datos;
    }

    private Object convertir(Col c, JsonElement e) {
        try {
            switch (c.tipo) {
                case STRING: {
                    String t = e.getAsString().trim();
                    if (c.max > 0 && t.length() > c.max) {
                        throw ApiException.badRequest(c.etiqueta + ": máximo " + c.max + " caracteres");
                    }
                    if (c.correo && !CORREO.matcher(t).matches()) {
                        throw ApiException.badRequest(c.etiqueta + ": no tiene un formato de correo válido");
                    }
                    return t;
                }
                case ENUM: {
                    String t = e.getAsString().trim();
                    if (!Arrays.asList(c.valores).contains(t)) {
                        throw ApiException.badRequest(c.etiqueta + ": la opción no es válida");
                    }
                    return t;
                }
                case INT: {
                    int v = e.getAsBigDecimal().intValueExact();
                    verificarMinimo(c, v);
                    return v;
                }
                case LONG: {
                    long v = e.getAsBigDecimal().longValueExact();
                    verificarMinimo(c, v);
                    return v;
                }
                case DECIMAL: {
                    BigDecimal v = e.getAsBigDecimal();
                    verificarMinimo(c, v.doubleValue());
                    return v.setScale(2, RoundingMode.HALF_UP);
                }
                case DATE:
                    return LocalDate.parse(e.getAsString().trim());
                case BOOL:
                    return e.getAsBoolean();
                default:
                    break;
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw ApiException.badRequest(c.etiqueta + ": el valor no tiene un formato válido");
        }
        throw new IllegalStateException("Tipo no soportado: " + c.tipo);
    }

    private void verificarMinimo(Col c, double valor) {
        if (c.min == null) {
            return;
        }
        String limite = BigDecimal.valueOf(c.min).stripTrailingZeros().toPlainString();
        if (c.minExclusivo && valor <= c.min) {
            throw ApiException.badRequest(c.etiqueta + ": debe ser mayor que " + limite);
        }
        if (!c.minExclusivo && valor < c.min) {
            throw ApiException.badRequest(c.etiqueta + ": debe ser mayor o igual a " + limite);
        }
    }
}
