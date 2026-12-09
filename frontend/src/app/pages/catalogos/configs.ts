import { CrudConfig, FuenteOpciones, Opcion } from '../../core/crud';

const PUESTOS: Opcion[] = [
  { valor: 'MAESTRO', etiqueta: 'Maestro' },
  { valor: 'LIMPIEZA', etiqueta: 'Limpieza' },
  { valor: 'BIBLIOTECA', etiqueta: 'Biblioteca' },
  { valor: 'MANTENIMIENTO', etiqueta: 'Mantenimiento' },
  { valor: 'ADMINISTRATIVO', etiqueta: 'Administrativo' },
];

/** CU-06 Gestionar empleados. */
export const EMPLEADOS: CrudConfig = {
  titulo: 'Empleados',
  subtitulo: 'Maestros, biblioteca, mantenimiento y personal administrativo',
  ruta: 'empleados',
  icono: 'badge',
  botonNuevo: 'Nuevo empleado',
  rolesVer: ['SUPER_ADMIN', 'ADMIN'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN'],
  busqueda: true,
  conEstado: true,
  filtros: [{ clave: 'puesto', etiqueta: 'Puesto', opciones: PUESTOS }],
  columnas: [
    { clave: 'nombres', titulo: 'Nombres' },
    { clave: 'apellidos', titulo: 'Apellidos' },
    { clave: 'puesto', titulo: 'Puesto', tipo: 'opcion', opciones: PUESTOS },
    { clave: 'fechaContratacion', titulo: 'Contratación', tipo: 'fecha' },
    { clave: 'salario', titulo: 'Salario', tipo: 'moneda' },
    { clave: 'activo', titulo: 'Estado', tipo: 'estado' },
  ],
  campos: [
    { clave: 'nombres', etiqueta: 'Nombres', tipo: 'texto', requerido: true, max: 80 },
    { clave: 'apellidos', etiqueta: 'Apellidos', tipo: 'texto', requerido: true, max: 80 },
    { clave: 'documento', etiqueta: 'Documento de identificación', tipo: 'texto', max: 20 },
    { clave: 'telefono', etiqueta: 'Teléfono', tipo: 'texto', max: 20 },
    { clave: 'email', etiqueta: 'Correo', tipo: 'texto', max: 120, email: true },
    { clave: 'direccion', etiqueta: 'Dirección', tipo: 'texto', max: 200 },
    { clave: 'puesto', etiqueta: 'Puesto', tipo: 'opcion', requerido: true, opciones: PUESTOS },
    { clave: 'fechaContratacion', etiqueta: 'Fecha de contratación', tipo: 'fecha', requerido: true },
    { clave: 'salario', etiqueta: 'Salario (Q)', tipo: 'decimal', requerido: true, min: 0 },
    {
      clave: 'usuarioId',
      etiqueta: 'ID de usuario del sistema',
      tipo: 'numero',
      ayuda: 'Opcional: número del usuario con el que inicia sesión',
    },
  ],
};

/** CU-07 Gestionar años lectivos (solo el Super Admin modifica). */
export const ANIOS_LECTIVOS: CrudConfig = {
  titulo: 'Años lectivos',
  subtitulo: 'Solo puede haber un año activo; al activar uno nuevo, el anterior se cierra',
  ruta: 'anios-lectivos',
  icono: 'event',
  botonNuevo: 'Nuevo año lectivo',
  rolesVer: ['SUPER_ADMIN', 'ADMIN'],
  puedeEscribir: ['SUPER_ADMIN'],
  busqueda: true,
  conEstado: false,
  columnas: [
    { clave: 'nombre', titulo: 'Nombre' },
    { clave: 'fechaInicio', titulo: 'Inicio', tipo: 'fecha' },
    { clave: 'fechaFin', titulo: 'Fin', tipo: 'fecha' },
    { clave: 'activo', titulo: 'Activo', tipo: 'estado', etiquetaSi: 'Activo', etiquetaNo: 'No activo' },
    { clave: 'cerrado', titulo: 'Cerrado', tipo: 'booleano' },
  ],
  campos: [
    { clave: 'nombre', etiqueta: 'Nombre', tipo: 'texto', requerido: true, max: 40, ayuda: 'Ejemplo: Ciclo 2027' },
    { clave: 'fechaInicio', etiqueta: 'Fecha de inicio', tipo: 'fecha', requerido: true },
    { clave: 'fechaFin', etiqueta: 'Fecha de fin', tipo: 'fecha', requerido: true },
  ],
  acciones: [
    {
      etiqueta: 'Activar año',
      icono: 'play_circle',
      ruta: 'activar',
      confirmar: 'Al activar este año se cierra el año activo anterior y sus notas ya no se podrán modificar.',
      mostrarSi: (f) => !f['activo'] && !f['cerrado'],
    },
    {
      etiqueta: 'Generar estructura desde la plantilla',
      icono: 'account_tree',
      ruta: 'generar-estructura',
      confirmar:
        'Se crearán los grados y secciones de este año a partir de la plantilla de grados por defecto. Los que ya existan no se tocan.',
      mostrarSi: (f) => !f['cerrado'],
    },
  ],
  editable: (f) => !f['cerrado'],
};

/** CU-10 Gestionar carreras de Diversificado. */
export const CARRERAS: CrudConfig = {
  titulo: 'Carreras',
  subtitulo: 'Carreras de Diversificado. Se desactivan, nunca se eliminan',
  ruta: 'carreras',
  icono: 'work',
  botonNuevo: 'Nueva carrera',
  rolesVer: ['SUPER_ADMIN', 'ADMIN'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN'],
  busqueda: true,
  conEstado: true,
  columnas: [
    { clave: 'nombre', titulo: 'Nombre' },
    { clave: 'descripcion', titulo: 'Descripción' },
    { clave: 'activo', titulo: 'Estado', tipo: 'estado' },
  ],
  campos: [
    { clave: 'nombre', etiqueta: 'Nombre', tipo: 'texto', requerido: true, max: 100 },
    { clave: 'descripcion', etiqueta: 'Descripción', tipo: 'textarea', max: 300 },
  ],
};

/** CU-11 Gestionar catálogo de cursos. */
export const CURSOS: CrudConfig = {
  titulo: 'Cursos',
  subtitulo: 'Catálogo de cursos que luego se asignan al currículo de cada grado',
  ruta: 'cursos',
  icono: 'menu_book',
  botonNuevo: 'Nuevo curso',
  rolesVer: ['SUPER_ADMIN', 'ADMIN'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN'],
  busqueda: true,
  conEstado: true,
  columnas: [
    { clave: 'codigo', titulo: 'Código' },
    { clave: 'nombre', titulo: 'Nombre' },
    { clave: 'descripcion', titulo: 'Descripción' },
    { clave: 'activo', titulo: 'Estado', tipo: 'estado' },
  ],
  campos: [
    { clave: 'codigo', etiqueta: 'Código', tipo: 'texto', requerido: true, max: 20 },
    { clave: 'nombre', etiqueta: 'Nombre', tipo: 'texto', requerido: true, max: 100 },
    { clave: 'descripcion', etiqueta: 'Descripción', tipo: 'textarea', max: 300 },
  ],
};

/** CU-14 Gestionar actividades extracurriculares. */
export const ACTIVIDADES: CrudConfig = {
  titulo: 'Actividades extracurriculares',
  subtitulo: 'Actividades con costo que se cobran desde Finanzas',
  ruta: 'actividades',
  icono: 'sports_soccer',
  botonNuevo: 'Nueva actividad',
  rolesVer: ['SUPER_ADMIN', 'ADMIN'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN'],
  busqueda: true,
  conEstado: true,
  columnas: [
    { clave: 'nombre', titulo: 'Nombre' },
    { clave: 'costo', titulo: 'Costo', tipo: 'moneda' },
    { clave: 'fecha', titulo: 'Fecha', tipo: 'fecha' },
    { clave: 'activo', titulo: 'Estado', tipo: 'estado' },
  ],
  campos: [
    { clave: 'nombre', etiqueta: 'Nombre', tipo: 'texto', requerido: true, max: 100 },
    { clave: 'descripcion', etiqueta: 'Descripción', tipo: 'textarea', max: 300 },
    { clave: 'costo', etiqueta: 'Costo (Q)', tipo: 'decimal', requerido: true, mayorQue: 0 },
    { clave: 'fecha', etiqueta: 'Fecha', tipo: 'fecha' },
  ],
};

// ---------------------------------------------------------------------
// Lote B: estructura académica
// ---------------------------------------------------------------------

/** Listas desplegables que se llenan desde la API. */
const NIVELES: FuenteOpciones = { ruta: 'niveles', etiquetas: ['nombre'] };
const ANIOS_ABIERTOS: FuenteOpciones = {
  ruta: 'anios-lectivos',
  etiquetas: ['nombre'],
  filtros: { cerrado: 'false' },
};
const ANIOS: FuenteOpciones = { ruta: 'anios-lectivos', etiquetas: ['nombre'] };
const CARRERAS_ACTIVAS: FuenteOpciones = { ruta: 'carreras', etiquetas: ['nombre'] };
const GRADOS: FuenteOpciones = {
  ruta: 'grados',
  etiquetas: ['nombre', 'carreraNombre', 'nivelNombre', 'anioNombre'],
};
const CURSOS_ACTIVOS: FuenteOpciones = { ruta: 'cursos', etiquetas: ['codigo', 'nombre'] };

/** CU-08 Configurar grados por defecto (solo Super Admin). */
export const PLANTILLA_GRADOS: CrudConfig = {
  titulo: 'Grados por defecto',
  subtitulo:
    'Plantilla que sirve de base para cada año nuevo. Un grado sin currículo no se podrá usar hasta definirlo',
  ruta: 'plantilla-grados',
  icono: 'view_list',
  botonNuevo: 'Nuevo grado de plantilla',
  rolesVer: ['SUPER_ADMIN'],
  puedeEscribir: ['SUPER_ADMIN'],
  busqueda: true,
  conEstado: true,
  filtros: [{ clave: 'nivelId', etiqueta: 'Nivel', fuente: NIVELES }],
  columnas: [
    { clave: 'nivelNombre', titulo: 'Nivel' },
    { clave: 'nombre', titulo: 'Grado' },
    { clave: 'numSecciones', titulo: 'Secciones' },
    { clave: 'cupoDefault', titulo: 'Cupo por sección' },
    { clave: 'activo', titulo: 'Estado', tipo: 'estado' },
  ],
  campos: [
    { clave: 'nivelId', etiqueta: 'Nivel', tipo: 'seleccion', requerido: true, fuente: NIVELES },
    { clave: 'nombre', etiqueta: 'Nombre del grado', tipo: 'texto', requerido: true, max: 60 },
    {
      clave: 'numSecciones',
      etiqueta: 'Número de secciones',
      tipo: 'numero',
      requerido: true,
      min: 1,
      ayuda: 'Se crean con letras: A, B, C...',
    },
    { clave: 'cupoDefault', etiqueta: 'Cupo por sección', tipo: 'numero', requerido: true, min: 1 },
  ],
};

/** CU-09 Gestionar grados (Nivel → Grado → Sección). */
export const GRADOS_CFG: CrudConfig = {
  titulo: 'Grados',
  subtitulo: 'Grados de cada año lectivo. En Diversificado llevan carrera',
  ruta: 'grados',
  icono: 'school',
  botonNuevo: 'Nuevo grado',
  rolesVer: ['SUPER_ADMIN', 'ADMIN'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN'],
  busqueda: true,
  conEstado: true,
  filtros: [
    { clave: 'anioLectivoId', etiqueta: 'Año lectivo', fuente: ANIOS },
    { clave: 'nivelId', etiqueta: 'Nivel', fuente: NIVELES },
  ],
  columnas: [
    { clave: 'anioNombre', titulo: 'Año' },
    { clave: 'nivelNombre', titulo: 'Nivel' },
    { clave: 'nombre', titulo: 'Grado' },
    { clave: 'carreraNombre', titulo: 'Carrera' },
    { clave: 'totalSecciones', titulo: 'Secciones' },
    { clave: 'totalCursos', titulo: 'Cursos' },
    {
      clave: 'habilitado',
      titulo: 'Inscripciones',
      tipo: 'booleano',
      etiquetaSi: 'Habilitado',
      etiquetaNo: 'Sin currículo',
    },
    { clave: 'activo', titulo: 'Estado', tipo: 'estado' },
  ],
  campos: [
    { clave: 'anioLectivoId', etiqueta: 'Año lectivo', tipo: 'seleccion', requerido: true, soloAlCrear: true, fuente: ANIOS_ABIERTOS },
    { clave: 'nivelId', etiqueta: 'Nivel', tipo: 'seleccion', requerido: true, soloAlCrear: true, fuente: NIVELES },
    {
      clave: 'carreraId',
      etiqueta: 'Carrera',
      tipo: 'seleccion',
      fuente: CARRERAS_ACTIVAS,
      ayuda: 'Solo para grados de Diversificado',
    },
    { clave: 'nombre', etiqueta: 'Nombre del grado', tipo: 'texto', requerido: true, max: 60 },
    { clave: 'cuotaInscripcion', etiqueta: 'Cuota de inscripción (Q)', tipo: 'decimal', requerido: true, min: 0 },
    { clave: 'cuotaMensual', etiqueta: 'Cuota mensual (Q)', tipo: 'decimal', requerido: true, min: 0 },
  ],
};

/** CU-09 Gestionar secciones de un grado. */
export const SECCIONES: CrudConfig = {
  titulo: 'Secciones',
  subtitulo: 'Secciones de cada grado con su cupo máximo',
  ruta: 'secciones',
  icono: 'groups',
  botonNuevo: 'Nueva sección',
  rolesVer: ['SUPER_ADMIN', 'ADMIN'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN'],
  busqueda: true,
  conEstado: true,
  filtros: [{ clave: 'gradoId', etiqueta: 'Grado', fuente: GRADOS }],
  columnas: [
    { clave: 'anioNombre', titulo: 'Año' },
    { clave: 'nivelNombre', titulo: 'Nivel' },
    { clave: 'gradoNombre', titulo: 'Grado' },
    { clave: 'carreraNombre', titulo: 'Carrera' },
    { clave: 'nombre', titulo: 'Sección' },
    { clave: 'cupoMaximo', titulo: 'Cupo' },
    { clave: 'inscritos', titulo: 'Inscritos' },
    { clave: 'activo', titulo: 'Estado', tipo: 'estado' },
  ],
  campos: [
    { clave: 'gradoId', etiqueta: 'Grado', tipo: 'seleccion', requerido: true, soloAlCrear: true, fuente: GRADOS },
    { clave: 'nombre', etiqueta: 'Nombre de la sección', tipo: 'texto', requerido: true, max: 20, ayuda: 'Ejemplo: A' },
    { clave: 'cupoMaximo', etiqueta: 'Cupo máximo', tipo: 'numero', requerido: true, min: 1 },
  ],
};

/** CU-12 Gestionar currículo de grado: se agregan y se quitan cursos. */
export const CURRICULO: CrudConfig = {
  titulo: 'Currículo de grado',
  subtitulo: 'Cursos que imparte cada grado. Un grado con al menos un curso queda habilitado',
  ruta: 'curriculo',
  icono: 'library_books',
  botonNuevo: 'Agregar curso a un grado',
  rolesVer: ['SUPER_ADMIN', 'ADMIN'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN'],
  busqueda: false,
  conEstado: false,
  sinEdicion: true,
  quitar: { confirmar: '¿Quitar este curso del currículo del grado?' },
  filtros: [{ clave: 'gradoId', etiqueta: 'Grado', fuente: GRADOS }],
  columnas: [
    { clave: 'anioNombre', titulo: 'Año' },
    { clave: 'nivelNombre', titulo: 'Nivel' },
    { clave: 'gradoNombre', titulo: 'Grado' },
    { clave: 'cursoCodigo', titulo: 'Código' },
    { clave: 'cursoNombre', titulo: 'Curso' },
  ],
  campos: [
    { clave: 'gradoId', etiqueta: 'Grado', tipo: 'seleccion', requerido: true, fuente: GRADOS },
    { clave: 'cursoId', etiqueta: 'Curso', tipo: 'seleccion', requerido: true, fuente: CURSOS_ACTIVOS },
  ],
};

/** CU-13 Asignar maestros a cursos y secciones del año activo. */
export const ASIGNACIONES: CrudConfig = {
  titulo: 'Maestros por curso',
  subtitulo: 'Cada maestro queda limitado a los cursos y secciones que se le asignan en el año activo',
  ruta: 'asignaciones',
  icono: 'assignment_ind',
  botonNuevo: 'Nueva asignación',
  rolesVer: ['SUPER_ADMIN', 'ADMIN'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN'],
  busqueda: false,
  conEstado: false,
  quitar: { confirmar: '¿Quitar la asignación de este maestro?' },
  confirmarEdicion: 'Se reemplazará al maestro actual de este curso en la sección. ¿Continuar?',
  filtros: [{ clave: 'gradoId', etiqueta: 'Grado', fuente: GRADOS }],
  columnas: [
    { clave: 'anioNombre', titulo: 'Año' },
    { clave: 'nivelNombre', titulo: 'Nivel' },
    { clave: 'gradoNombre', titulo: 'Grado' },
    { clave: 'seccionNombre', titulo: 'Sección' },
    { clave: 'cursoNombre', titulo: 'Curso' },
    { clave: 'maestroNombre', titulo: 'Maestro' },
  ],
  campos: [
    {
      clave: 'seccionId',
      etiqueta: 'Sección',
      tipo: 'seleccion',
      requerido: true,
      soloAlCrear: true,
      fuente: {
        ruta: 'secciones',
        etiquetas: ['nombre', 'gradoNombre', 'carreraNombre', 'nivelNombre'],
        filtros: { anioActivo: 'true' },
      },
      ayuda: 'Solo secciones del año lectivo activo',
    },
    {
      clave: 'cursoId',
      etiqueta: 'Curso',
      tipo: 'seleccion',
      requerido: true,
      soloAlCrear: true,
      fuente: {
        ruta: 'curriculo',
        valor: 'cursoId',
        etiquetas: ['cursoCodigo', 'cursoNombre'],
        dependeDe: { campo: 'seccionId', param: 'seccionId' },
      },
      ayuda: 'Cursos del currículo del grado de la sección',
    },
    {
      clave: 'empleadoId',
      etiqueta: 'Maestro',
      tipo: 'seleccion',
      requerido: true,
      fuente: { ruta: 'empleados', etiquetas: ['nombres', 'apellidos'], filtros: { puesto: 'MAESTRO' } },
      ayuda: 'Solo maestros activos',
    },
  ],
};

// ---------------------------------------------------------------------
// Lote C: estudiantes, inscripciones y expediente
// ---------------------------------------------------------------------

const ESTADOS_ESTUDIANTE: Opcion[] = [
  { valor: 'ACTIVO', etiqueta: 'Activo' },
  { valor: 'INACTIVO', etiqueta: 'Inactivo' },
  { valor: 'GRADUADO', etiqueta: 'Graduado' },
];
const GENEROS: Opcion[] = [
  { valor: 'M', etiqueta: 'Masculino' },
  { valor: 'F', etiqueta: 'Femenino' },
];
const SI_NO: Opcion[] = [
  { valor: 'true', etiqueta: 'Sí' },
  { valor: 'false', etiqueta: 'No' },
];

/** Estudiantes que se pueden inscribir (solo Activos), con búsqueda por nombre o código. */
const ESTUDIANTES_ACTIVOS: FuenteOpciones = {
  ruta: 'estudiantes',
  etiquetas: ['codigo', 'nombres', 'apellidos'],
  filtros: { estado: 'ACTIVO' },
};

/** CU-15 Gestionar estudiantes (no se eliminan: cambian de estado). */
export const ESTUDIANTES: CrudConfig = {
  titulo: 'Estudiantes',
  subtitulo: 'Datos personales y médicos. Los encargados se registran desde el expediente',
  ruta: 'estudiantes',
  icono: 'person',
  botonNuevo: 'Nuevo estudiante',
  rolesVer: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'],
  busqueda: true,
  conEstado: false,
  expediente: true,
  filtros: [{ clave: 'estado', etiqueta: 'Estado', opciones: ESTADOS_ESTUDIANTE }],
  columnas: [
    { clave: 'codigo', titulo: 'Código' },
    { clave: 'nombres', titulo: 'Nombres' },
    { clave: 'apellidos', titulo: 'Apellidos' },
    { clave: 'inscripcionActual', titulo: 'Inscripción actual' },
    {
      clave: 'totalEncargados',
      titulo: 'Encargado',
      tipo: 'booleano',
      etiquetaSi: 'Registrado',
      etiquetaNo: 'Falta registrar',
    },
    { clave: 'estado', titulo: 'Estado', tipo: 'opcion', opciones: ESTADOS_ESTUDIANTE },
  ],
  campos: [
    { clave: 'codigo', etiqueta: 'Código', tipo: 'texto', requerido: true, max: 20 },
    { clave: 'nombres', etiqueta: 'Nombres', tipo: 'texto', requerido: true, max: 80 },
    { clave: 'apellidos', etiqueta: 'Apellidos', tipo: 'texto', requerido: true, max: 80 },
    { clave: 'documento', etiqueta: 'Documento de identificación', tipo: 'texto', max: 20 },
    { clave: 'fechaNacimiento', etiqueta: 'Fecha de nacimiento', tipo: 'fecha', requerido: true },
    { clave: 'genero', etiqueta: 'Género', tipo: 'opcion', requerido: true, opciones: GENEROS },
    { clave: 'direccion', etiqueta: 'Dirección', tipo: 'texto', max: 200 },
    { clave: 'telefono', etiqueta: 'Teléfono', tipo: 'texto', max: 20 },
    { clave: 'email', etiqueta: 'Correo', tipo: 'texto', max: 120, email: true },
    { clave: 'tipoSangre', etiqueta: 'Tipo de sangre', tipo: 'texto', max: 5, ayuda: 'Ejemplo: O+, A-, AB+' },
    { clave: 'alergias', etiqueta: 'Alergias', tipo: 'texto', max: 200 },
    { clave: 'condicionesMedicas', etiqueta: 'Condiciones médicas', tipo: 'textarea', max: 300 },
    { clave: 'contactoEmergencia', etiqueta: 'Contacto de emergencia', tipo: 'texto', max: 120 },
    { clave: 'telefonoEmergencia', etiqueta: 'Teléfono de emergencia', tipo: 'texto', max: 20 },
    {
      clave: 'usuarioId',
      etiqueta: 'ID de usuario del portal',
      tipo: 'numero',
      ayuda: 'Opcional: usuario con el que el estudiante consulta su información',
    },
    { clave: 'estado', etiqueta: 'Estado', tipo: 'opcion', requerido: true, opciones: ESTADOS_ESTUDIANTE, porDefecto: 'ACTIVO' },
  ],
};

/** CU-15 paso 3: formulario de encargados. Se usa desde el expediente (no tiene pantalla propia). */
export const ENCARGADOS_CFG: CrudConfig = {
  titulo: 'Encargado',
  subtitulo: 'Encargados o padres del estudiante',
  ruta: 'encargados',
  icono: 'family_restroom',
  botonNuevo: 'Agregar encargado',
  rolesVer: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'],
  puedeEscribir: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'],
  busqueda: false,
  conEstado: false,
  columnas: [],
  campos: [
    { clave: 'nombre', etiqueta: 'Nombre completo', tipo: 'texto', requerido: true, max: 120 },
    { clave: 'parentesco', etiqueta: 'Parentesco', tipo: 'texto', requerido: true, max: 40, ayuda: 'Madre, padre, tutor...' },
    { clave: 'telefono', etiqueta: 'Teléfono', tipo: 'texto', requerido: true, max: 20 },
    { clave: 'email', etiqueta: 'Correo', tipo: 'texto', max: 120, email: true },
    { clave: 'direccion', etiqueta: 'Dirección', tipo: 'texto', max: 200 },
    { clave: 'principal', etiqueta: '¿Es el encargado principal?', tipo: 'opcion', requerido: true, opciones: SI_NO, porDefecto: 'false' },
  ],
};

/** CU-16 Inscribir estudiante (Secretaria). Año, fecha y usuario los pone el servidor. */
export const INSCRIPCIONES: CrudConfig = {
  titulo: 'Inscripciones',
  subtitulo: 'Inscribe a un estudiante activo en un grado y sección del año lectivo activo',
  ruta: 'inscripciones',
  icono: 'how_to_reg',
  botonNuevo: 'Nueva inscripción',
  mensajeCreado: 'Inscripción registrada. El pago de inscripción se registra en Finanzas.',
  rolesVer: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'],
  puedeEscribir: ['SUPER_ADMIN', 'SECRETARIA'],
  busqueda: false,
  conEstado: false,
  sinEdicion: true,
  filtros: [
    { clave: 'anioLectivoId', etiqueta: 'Año lectivo', fuente: ANIOS },
    { clave: 'gradoId', etiqueta: 'Grado', fuente: GRADOS },
  ],
  columnas: [
    { clave: 'anioNombre', titulo: 'Año' },
    { clave: 'estudianteNombre', titulo: 'Estudiante' },
    { clave: 'nivelNombre', titulo: 'Nivel' },
    { clave: 'gradoNombre', titulo: 'Grado' },
    { clave: 'carreraNombre', titulo: 'Carrera' },
    { clave: 'seccionNombre', titulo: 'Sección' },
    { clave: 'fecha', titulo: 'Fecha', tipo: 'fecha' },
    { clave: 'registradaPor', titulo: 'Registrada por' },
  ],
  campos: [
    {
      clave: 'estudianteId',
      etiqueta: 'Estudiante',
      tipo: 'buscador',
      requerido: true,
      fuente: ESTUDIANTES_ACTIVOS,
      ayuda: 'Escribe nombre o código. Solo aparecen estudiantes activos',
    },
    { clave: 'nivelId', etiqueta: 'Nivel', tipo: 'seleccion', requerido: true, fuente: NIVELES },
    {
      clave: 'gradoId',
      etiqueta: 'Grado',
      tipo: 'seleccion',
      requerido: true,
      fuente: {
        ruta: 'grados',
        etiquetas: ['nombre', 'carreraNombre'],
        filtros: { anioActivo: 'true' },
        dependeDe: { campo: 'nivelId', param: 'nivelId' },
      },
      ayuda: 'En Diversificado el grado ya incluye la carrera',
    },
    {
      clave: 'seccionId',
      etiqueta: 'Sección',
      tipo: 'seleccion',
      requerido: true,
      fuente: {
        ruta: 'secciones',
        etiquetas: ['nombre'],
        formato: (f) => `${f['nombre']} (${f['cupoMaximo'] - f['inscritos']} cupos libres)`,
        dependeDe: { campo: 'gradoId', param: 'gradoId' },
      },
    },
  ],
};

/** Todas las pantallas de catálogo: las rutas y el menú se generan a partir de esta lista. */
export const CATALOGOS: CrudConfig[] = [
  EMPLEADOS,
  ANIOS_LECTIVOS,
  CARRERAS,
  CURSOS,
  ACTIVIDADES,
  PLANTILLA_GRADOS,
  GRADOS_CFG,
  SECCIONES,
  CURRICULO,
  ASIGNACIONES,
  ESTUDIANTES,
  INSCRIPCIONES,
];
