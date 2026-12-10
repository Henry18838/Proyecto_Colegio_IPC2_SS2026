import { Rol } from './models';
import { CATALOGOS } from '../pages/catalogos/configs';

export interface MenuItem {
  label: string;
  icon: string;
  route: string;
  /** Si se omite, lo ve cualquier usuario con sesión. */
  roles?: Rol[];
}

/** Menú lateral. Cada módulo nuevo se agrega aquí y en app.routes.ts con los mismos roles. */
export const MENU: MenuItem[] = [
  { label: 'Inicio', icon: 'home', route: '/inicio' },
  { label: 'Usuarios', icon: 'group', route: '/usuarios', roles: ['SUPER_ADMIN', 'ADMIN'] },

  { label: 'Mis cursos', icon: 'class', route: '/docencia', roles: ['MAESTRO'] },
  { label: 'Expediente', icon: 'folder_shared', route: '/expediente', roles: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'] },
  { label: 'Pagos', icon: 'payments', route: '/pagos', roles: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'] },
  { label: 'Solvencias', icon: 'verified', route: '/solvencias', roles: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'] },
  ...CATALOGOS.map((c) => ({ label: c.titulo, icon: c.icono, route: '/' + c.ruta, roles: c.rolesVer })),
];
