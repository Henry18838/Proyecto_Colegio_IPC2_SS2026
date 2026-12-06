export type Rol =
  | 'SUPER_ADMIN'
  | 'ADMIN'
  | 'SECRETARIA'
  | 'MAESTRO'
  | 'BIBLIOTECARIO'
  | 'ESTUDIANTE'
  | 'PERSONAL';

export const ROL_LABEL: Record<Rol, string> = {
  SUPER_ADMIN: 'Super Admin',
  ADMIN: 'Admin',
  SECRETARIA: 'Secretaria',
  MAESTRO: 'Maestro',
  BIBLIOTECARIO: 'Bibliotecario',
  ESTUDIANTE: 'Estudiante',
  PERSONAL: 'Personal de mantenimiento/limpieza',
};

/** Roles que gestiona un Admin (CU-05). */
export const ROLES_OPERATIVOS: Rol[] = ['SECRETARIA', 'MAESTRO', 'BIBLIOTECARIO', 'ESTUDIANTE', 'PERSONAL'];
/** Roles que solo gestiona un Super Admin (CU-04). */
export const ROLES_ADMINISTRATIVOS: Rol[] = ['SUPER_ADMIN', 'ADMIN'];

export interface Usuario {
  id: number;
  username: string;
  email: string;
  nombre: string;
  rol: Rol;
  activo: boolean;
  createdAt?: string;
}

export interface Page<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}

export interface LoginResponse {
  token: string;
  usuario: Usuario;
}

export interface UsuarioForm {
  username: string;
  email: string;
  nombre: string;
  rol: Rol;
  password?: string;
}
