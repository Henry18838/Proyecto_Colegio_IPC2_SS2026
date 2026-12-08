import { Rol } from './models';

/** Un registro cualquiera que devuelve la API (las claves vienen en camelCase). */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export type Fila = Record<string, any>;

export interface Opcion {
  valor: string;
  etiqueta: string;
}

export type TipoCampo = 'texto' | 'textarea' | 'numero' | 'decimal' | 'fecha' | 'opcion';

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
  opciones: Opcion[];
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
}
