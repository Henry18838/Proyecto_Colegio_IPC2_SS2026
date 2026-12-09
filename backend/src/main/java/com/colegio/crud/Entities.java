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
            .filtroSql("cerrado", "t.cerrado = (? = 'true')")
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
            .escriben(AD, SA)
            .hookEstado(Reglas::estadoCurso);

    /** CU-14 Gestionar actividades extracurriculares (se pagan desde Finanzas). */
    public static final EntityDef ACTIVIDADES = new EntityDef("actividades_colegio")
            .col(Col.texto("nombre", "Nombre", 100).req().buscar())
            .col(Col.texto("descripcion", "Descripción", 300))
            .col(Col.decimal("costo", "Costo").req().mayorQue(0))
            .col(Col.fecha("fecha", "Fecha"))
            .activo("activa")
            .leen(AD, SA, SEC, MAE)
            .escriben(AD, SA);

    // ------------------------------------------------------------------
    // Lote B: estructura académica
    // ------------------------------------------------------------------

    /** Niveles fijos del colegio (solo lectura): sirven para llenar listas desplegables. */
    public static final EntityDef NIVELES = new EntityDef("niveles")
            .col(Col.texto("nombre", "Nombre", 30).soloLectura())
            .col(Col.entero("orden", "Orden").soloLectura())
            .orden("t.orden");

    /** CU-08 Configurar grados por defecto (plantilla). Solo el Super Admin la modifica. */
    public static final EntityDef PLANTILLA_GRADOS = new EntityDef("plantilla_grados")
            .col(Col.entero("nivel_id", "Nivel").req())
            .col(Col.texto("nombre", "Nombre", 60).req().buscar())
            .col(Col.entero("num_secciones", "Número de secciones").req().min(1))
            .col(Col.entero("cupo_default", "Cupo por sección").req().min(1))
            .activo("activo")
            .filtro("nivelId")
            .extra("JOIN niveles nv ON nv.id = t.nivel_id", "nv.nombre", "nivelNombre")
            .leen(AD, SA)
            .escriben(SA)
            .orden("nv.orden, t.nombre")
            .hook(Reglas::plantillaGrado);

    /** CU-09 Gestionar grados de un año lectivo (en Diversificado llevan carrera). */
    public static final EntityDef GRADOS = new EntityDef("grados")
            .col(Col.largo("anio_lectivo_id", "Año lectivo").req())
            .col(Col.entero("nivel_id", "Nivel").req())
            .col(Col.largo("carrera_id", "Carrera"))
            .col(Col.texto("nombre", "Nombre", 60).req().buscar())
            .col(Col.decimal("cuota_inscripcion", "Cuota de inscripción").req().min(0))
            .col(Col.decimal("cuota_mensual", "Cuota mensual").req().min(0))
            .activo("activo")
            .filtro("anioLectivoId", "nivelId", "carreraId")
            .filtroSql("anioActivo", "al.activo = (? = 'true')")
            .extra("JOIN anios_lectivos al ON al.id = t.anio_lectivo_id", "al.nombre", "anioNombre")
            .extra("JOIN niveles nv ON nv.id = t.nivel_id", "nv.nombre", "nivelNombre")
            .extra("LEFT JOIN carreras ca ON ca.id = t.carrera_id", "ca.nombre", "carreraNombre")
            .extra(null, "(SELECT COUNT(*) FROM secciones s WHERE s.grado_id = t.id AND s.activa = TRUE)",
                    "totalSecciones")
            .extra(null, "(SELECT COUNT(*) FROM curriculo cu WHERE cu.grado_id = t.id)", "totalCursos")
            .extra(null, "IF(EXISTS(SELECT 1 FROM curriculo cu WHERE cu.grado_id = t.id), 1, 0)", "habilitado")
            .leen(AD, SA, SEC, MAE)
            .escriben(AD, SA)
            .orden("al.fecha_inicio DESC, nv.orden, t.nombre")
            .hook(Reglas::grado)
            .hookEstado(Reglas::estadoGrado);

    /** CU-09 Gestionar secciones de un grado (nombre y cupo máximo). */
    public static final EntityDef SECCIONES = new EntityDef("secciones")
            .col(Col.largo("grado_id", "Grado").req())
            .col(Col.texto("nombre", "Nombre", 20).req().buscar())
            .col(Col.entero("cupo_maximo", "Cupo máximo").req().min(1))
            .activo("activa")
            .filtro("gradoId")
            .filtroSql("anioActivo", "al.activo = (? = 'true')")
            .extra("JOIN grados g ON g.id = t.grado_id", "g.nombre", "gradoNombre")
            .extra("JOIN niveles nv ON nv.id = g.nivel_id", "nv.nombre", "nivelNombre")
            .extra("LEFT JOIN carreras ca ON ca.id = g.carrera_id", "ca.nombre", "carreraNombre")
            .extra("JOIN anios_lectivos al ON al.id = g.anio_lectivo_id", "al.nombre", "anioNombre")
            .extra(null, "(SELECT COUNT(*) FROM inscripciones i WHERE i.seccion_id = t.id)", "inscritos")
            .leen(AD, SA, SEC, MAE)
            .escriben(AD, SA)
            .orden("al.fecha_inicio DESC, nv.orden, g.nombre, t.nombre")
            .hook(Reglas::seccion)
            .hookEstado(Reglas::estadoSeccion);

    /** CU-12 Currículo de grado: qué cursos imparte cada grado. Se agregan y se quitan. */
    public static final EntityDef CURRICULO = new EntityDef("curriculo")
            .col(Col.largo("grado_id", "Grado").req())
            .col(Col.largo("curso_id", "Curso").req())
            .filtro("gradoId", "cursoId")
            .filtroSql("seccionId", "t.grado_id = (SELECT s.grado_id FROM secciones s WHERE s.id = ?)")
            .extra("JOIN cursos cu ON cu.id = t.curso_id", "cu.codigo", "cursoCodigo")
            .extra("JOIN cursos cu ON cu.id = t.curso_id", "cu.nombre", "cursoNombre")
            .extra("JOIN grados g ON g.id = t.grado_id", "g.nombre", "gradoNombre")
            .extra("JOIN niveles nv ON nv.id = g.nivel_id", "nv.nombre", "nivelNombre")
            .extra("JOIN anios_lectivos al ON al.id = g.anio_lectivo_id", "al.nombre", "anioNombre")
            .leen(AD, SA, SEC, MAE)
            .escriben(AD, SA)
            .orden("al.fecha_inicio DESC, nv.orden, g.nombre, cu.codigo")
            .hook(Reglas::curriculo)
            .quitable(Reglas::quitarCurriculo);

    /** CU-13 Asignar maestros a cursos y secciones. */
    public static final EntityDef ASIGNACIONES = new EntityDef("asignaciones")
            .col(Col.largo("seccion_id", "Sección").req())
            .col(Col.largo("curso_id", "Curso").req())
            .col(Col.largo("empleado_id", "Maestro").req())
            .filtro("seccionId", "cursoId", "empleadoId")
            .filtroSql("gradoId", "s.grado_id = ?")
            .filtroSql("anioLectivoId", "g.anio_lectivo_id = ?")
            .extra("JOIN secciones s ON s.id = t.seccion_id", "s.nombre", "seccionNombre")
            .extra("JOIN grados g ON g.id = s.grado_id", "g.nombre", "gradoNombre")
            .extra("JOIN niveles nv ON nv.id = g.nivel_id", "nv.nombre", "nivelNombre")
            .extra("JOIN anios_lectivos al ON al.id = g.anio_lectivo_id", "al.nombre", "anioNombre")
            .extra("JOIN cursos cu ON cu.id = t.curso_id", "cu.nombre", "cursoNombre")
            .extra("JOIN empleados e ON e.id = t.empleado_id", "CONCAT(e.nombres, ' ', e.apellidos)",
                    "maestroNombre")
            .leen(AD, SA)
            .escriben(AD, SA)
            .orden("al.fecha_inicio DESC, nv.orden, g.nombre, s.nombre, cu.nombre")
            .hook(Reglas::asignacion)
            .quitable(null);

    // ------------------------------------------------------------------
    // Lote C: estudiantes, inscripciones y expediente
    // ------------------------------------------------------------------

    /** CU-15 Gestionar estudiantes. No se eliminan: cambian de estado (Activo, Inactivo, Graduado). */
    public static final EntityDef ESTUDIANTES = new EntityDef("estudiantes")
            .col(Col.texto("codigo", "Código", 20).req().buscar().unico())
            .col(Col.texto("nombres", "Nombres", 80).req().buscar())
            .col(Col.texto("apellidos", "Apellidos", 80).req().buscar())
            .col(Col.texto("documento", "Documento", 20).buscar().unico())
            .col(Col.fecha("fecha_nacimiento", "Fecha de nacimiento").req())
            .col(Col.opcion("genero", "Género", "M", "F").req())
            .col(Col.texto("direccion", "Dirección", 200))
            .col(Col.texto("telefono", "Teléfono", 20))
            .col(Col.texto("email", "Correo", 120).correo())
            .col(Col.texto("tipo_sangre", "Tipo de sangre", 5))
            .col(Col.texto("alergias", "Alergias", 200))
            .col(Col.texto("condiciones_medicas", "Condiciones médicas", 300))
            .col(Col.texto("contacto_emergencia", "Contacto de emergencia", 120))
            .col(Col.texto("telefono_emergencia", "Teléfono de emergencia", 20))
            .col(Col.largo("usuario_id", "ID de usuario").unico())
            .col(Col.opcion("estado", "Estado", "ACTIVO", "INACTIVO", "GRADUADO").req())
            .filtro("estado")
            .extra(null, "(SELECT COUNT(*) FROM encargados en WHERE en.estudiante_id = t.id)", "totalEncargados")
            .extra(null, "(SELECT CONCAT(g.nombre, ' ', s.nombre) FROM inscripciones i "
                    + "JOIN secciones s ON s.id = i.seccion_id JOIN grados g ON g.id = s.grado_id "
                    + "JOIN anios_lectivos a ON a.id = i.anio_lectivo_id "
                    + "WHERE i.estudiante_id = t.id AND a.activo = TRUE LIMIT 1)", "inscripcionActual")
            .leen(AD, SA, SEC)
            .escriben(AD, SA, SEC)
            .orden("t.apellidos, t.nombres")
            .hook(Reglas::estudiante);

    /** CU-15 paso 3: encargados o padres del estudiante. Se pueden quitar (no guardan historial propio). */
    public static final EntityDef ENCARGADOS = new EntityDef("encargados")
            .col(Col.largo("estudiante_id", "Estudiante").req())
            .col(Col.texto("nombre", "Nombre", 120).req().buscar())
            .col(Col.texto("parentesco", "Parentesco", 40).req())
            .col(Col.texto("telefono", "Teléfono", 20).req())
            .col(Col.texto("email", "Correo", 120).correo())
            .col(Col.texto("direccion", "Dirección", 200))
            .col(Col.booleano("principal", "Principal").req())
            .filtro("estudianteId")
            .leen(AD, SA, SEC)
            .escriben(AD, SA, SEC)
            .orden("t.principal DESC, t.nombre")
            .hook(Reglas::encargado)
            .quitable(null);

    /**
     * CU-16 Inscripciones. Solo se consultan por este CRUD: la inscripción se crea desde
     * InscripcionServlet, en una transacción que verifica cupo, currículo y ciclo activo.
     */
    public static final EntityDef INSCRIPCIONES = new EntityDef("inscripciones")
            .col(Col.largo("estudiante_id", "Estudiante").req())
            .col(Col.largo("seccion_id", "Sección").req())
            .col(Col.largo("anio_lectivo_id", "Año lectivo").req())
            .col(Col.fecha("fecha", "Fecha").req())
            .col(Col.largo("secretaria_id", "Registrada por").req())
            .filtro("estudianteId", "anioLectivoId")
            .filtroSql("gradoId", "s.grado_id = ?")
            .extra("JOIN estudiantes e ON e.id = t.estudiante_id",
                    "CONCAT(e.codigo, ' · ', e.nombres, ' ', e.apellidos)", "estudianteNombre")
            .extra("JOIN secciones s ON s.id = t.seccion_id", "s.nombre", "seccionNombre")
            .extra("JOIN grados g ON g.id = s.grado_id", "g.nombre", "gradoNombre")
            .extra("JOIN niveles nv ON nv.id = g.nivel_id", "nv.nombre", "nivelNombre")
            .extra("LEFT JOIN carreras ca ON ca.id = g.carrera_id", "ca.nombre", "carreraNombre")
            .extra("JOIN anios_lectivos al ON al.id = t.anio_lectivo_id", "al.nombre", "anioNombre")
            .extra("JOIN usuarios u ON u.id = t.secretaria_id", "u.username", "registradaPor")
            .leen(AD, SA, SEC)
            .escriben(SA, SEC)
            .orden("t.fecha DESC, t.id DESC");
}
