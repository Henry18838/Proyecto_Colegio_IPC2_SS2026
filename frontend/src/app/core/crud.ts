import { Rol } from './models';

/** Un registro cualquiera que devuelve la API (las claves vienen en camelCase). */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export type Fila = Record<string, any>;

export interface Opcion {
  valor: string | number;
  etiqueta: string;
}

/**
 * De dónde salen las opciones de una lista desplegable cuando vienen de la API
 * (por ejemplo, los grados o los maestros): se piden a GET /api/{ruta}.
 */
export interface FuenteOpciones {
  ruta: string;
  /** Clave del registro que se guarda como valor. Por defecto 'id'. */
  valor?: string;
  /** Claves cuyos valores se unen para formar el texto visible. */
  etiquetas: string[];
  /** Filtros fijos de la consulta (por ejemplo, { puesto: 'MAESTRO' }). */
  filtros?: Record<string, string>;
  /** Si las opciones dependen de otro campo del formulario: su valor viaja como parámetro. */
  dependeDe?: { campo: string; param: string };
  /** Texto visible armado a mano (si no basta con unir las etiquetas). */
  formato?: (fila: Fila) => string;
}

export type TipoCampo = 'texto' | 'textarea' | 'numero' | 'decimal' | 'fecha' | 'opcion' | 'seleccion' | 'buscador';

/** Un campo del formulario de crear/editar. */
export interface CampoDef {
  clave: string;
  etiqueta: string;
  tipo: TipoCampo;
  requerido?: boolean;
  max?: number;
  min?: number;
  mayorQue?: number;
  email?: boolean;
  ayuda?: string;
  opciones?: Opcion[];
  /** Para tipo 'seleccion': opciones que vienen de la API. */
  fuente?: FuenteOpciones;
  /** El campo se puede elegir al crear, pero no cambia al editar. */
  soloAlCrear?: boolean;
  /** Valor con el que arranca el formulario al crear. */
  porDefecto?: string | number;
}

export type TipoColumna = 'texto' | 'fecha' | 'moneda' | 'opcion' | 'booleano' | 'estado';

/** Una columna de la tabla del listado. */
export interface ColumnaDef {
  clave: string;
  titulo: string;
  tipo?: TipoColumna;
  opciones?: Opcion[];
  etiquetaSi?: string;
  etiquetaNo?: string;
}

/** Una acción extra por fila: llama a PUT /api/{ruta}/{id}/{accion}. */
export interface AccionDef {
  etiqueta: string;
  icono: string;
  ruta: string;
  confirmar?: string;
  mostrarSi?: (fila: Fila) => boolean;
}

export interface FiltroDef {
  clave: string;
  etiqueta: string;
  opciones?: Opcion[];
  fuente?: FuenteOpciones;
}

/** Configuración de una pantalla de catálogo: con esto la página genérica se arma sola. */
export interface CrudConfig {
  titulo: string;
  subtitulo: string;
  ruta: string;
  icono: string;
  botonNuevo: string;
  /** Roles que pueden abrir la pantalla (menú y guard). */
  rolesVer: Rol[];
  /** Roles que pueden crear, editar y cambiar estado. */
  puedeEscribir: Rol[];
  busqueda: boolean;
  /** true si el registro se activa/desactiva (nunca se elimina). */
  conEstado: boolean;
  columnas: ColumnaDef[];
  campos: CampoDef[];
  filtros?: FiltroDef[];
  acciones?: AccionDef[];
  editable?: (fila: Fila) => boolean;
  /** true si las filas no se editan, solo se agregan y se quitan (currículo). */
  sinEdicion?: boolean;
  /** Tablas de relación: permite quitar una fila (DELETE) tras confirmar. */
  quitar?: { confirmar: string };
  /** Mensaje al crear un registro (si no, "Registro creado"). */
  mensajeCreado?: string;
  /** true agrega un botón por fila que abre el expediente del estudiante. */
  expediente?: boolean;
  /** Si se indica, al guardar una edición se pide confirmar con este mensaje (reemplazo de maestro). */
  confirmarEdicion?: string;
}
