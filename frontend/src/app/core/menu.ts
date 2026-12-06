import { Rol } from './models';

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
];
