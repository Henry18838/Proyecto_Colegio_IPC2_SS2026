import { CrudConfig, Opcion } from '../../core/crud';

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

/** Todas las pantallas de catálogo: las rutas y el menú se generan a partir de esta lista. */
export const CATALOGOS: CrudConfig[] = [EMPLEADOS, ANIOS_LECTIVOS, CARRERAS, CURSOS, ACTIVIDADES];
