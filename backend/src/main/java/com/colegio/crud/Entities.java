package com.colegio.crud;

import com.colegio.model.Roles;

/**
 * Catálogo de entidades que usan el CRUD genérico. Para agregar un módulo nuevo de este tipo:
 * se define aquí su EntityDef y se crea un servlet de 10 líneas que lo devuelve.
 */
public final class Entities {

    private static final String SA = Roles.SUPER_ADMIN;
    private static final String AD = Roles.ADMIN;
    private static final String SEC = Roles.SECRETARIA;
    private static final String MAE = Roles.MAESTRO;

    private Entities() {
    }

    /** CU-06 Gestionar empleados (Admin y Super Admin). */
    public static final EntityDef EMPLEADOS = new EntityDef("empleados")
            .col(Col.texto("nombres", "Nombres", 80).req().buscar())
            .col(Col.texto("apellidos", "Apellidos", 80).req().buscar())
            .col(Col.texto("documento", "Documento", 20).buscar().unico())
            .col(Col.texto("telefono", "Teléfono", 20))
            .col(Col.texto("email", "Correo", 120).correo().buscar())
            .col(Col.texto("direccion", "Dirección", 200))
            .col(Col.opcion("puesto", "Puesto", "MAESTRO", "LIMPIEZA", "BIBLIOTECA", "MANTENIMIENTO",
                    "ADMINISTRATIVO").req())
            .col(Col.fecha("fecha_contratacion", "Fecha de contratación").req())
            .col(Col.decimal("salario", "Salario").req().min(0))
            .col(Col.largo("usuario_id", "ID de usuario").unico())
            .activo("activo")
            .filtro("puesto")
            .leen(AD, SA)
            .escriben(AD, SA)
            .hook(Reglas::empleado);

    /** CU-07 Gestionar años lectivos (solo Super Admin escribe; todos los autenticados leen). */
    public static final EntityDef ANIOS_LECTIVOS = new EntityDef("anios_lectivos")
            .col(Col.texto("nombre", "Nombre", 40).req().buscar().unico())
            .col(Col.fecha("fecha_inicio", "Fecha de inicio").req())
            .col(Col.fecha("fecha_fin", "Fecha de fin").req())
            .col(Col.booleano("activo", "Activo").soloLectura())
            .col(Col.booleano("cerrado", "Cerrado").soloLectura())
            .escriben(SA)
            .orden("t.fecha_inicio DESC")
            .hook(Reglas::anioLectivo);

    /** CU-10 Gestionar carreras de Diversificado (se desactivan, nunca se eliminan). */
    public static final EntityDef CARRERAS = new EntityDef("carreras")
            .col(Col.texto("nombre", "Nombre", 100).req().buscar().unico())
            .col(Col.texto("descripcion", "Descripción", 300))
            .activo("activa")
            .leen(AD, SA, SEC, MAE)
            .escriben(AD, SA);

    /** CU-11 Gestionar catálogo de cursos. */
    public static final EntityDef CURSOS = new EntityDef("cursos")
            .col(Col.texto("codigo", "Código", 20).req().buscar().unico())
            .col(Col.texto("nombre", "Nombre", 100).req().buscar())
            .col(Col.texto("descripcion", "Descripción", 300))
            .activo("activo")
            .leen(AD, SA, SEC, MAE)
            .escriben(AD, SA);

    /** CU-14 Gestionar actividades extracurriculares (se pagan desde Finanzas). */
    public static final EntityDef ACTIVIDADES = new EntityDef("actividades_colegio")
            .col(Col.texto("nombre", "Nombre", 100).req().buscar())
            .col(Col.texto("descripcion", "Descripción", 300))
            .col(Col.decimal("costo", "Costo").req().mayorQue(0))
            .col(Col.fecha("fecha", "Fecha"))
            .activo("activa")
            .leen(AD, SA, SEC, MAE)
            .escriben(AD, SA);
}
