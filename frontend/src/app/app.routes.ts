import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/auth.guard';
import { CATALOGOS } from './pages/catalogos/configs';

export const routes: Routes = [
  // ---- Públicas ----
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/login/login').then((m) => m.Login),
  },
  {
    path: 'olvide-contrasena',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/forgot-password/forgot-password').then((m) => m.ForgotPassword),
  },
  {
    path: 'restablecer',
    loadComponent: () => import('./pages/reset-password/reset-password').then((m) => m.ResetPassword),
  },

  // ---- Privadas (requieren sesión; cada módulo además exige su rol) ----
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell/shell').then((m) => m.Shell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'inicio' },
      { path: 'inicio', loadComponent: () => import('./pages/home/home').then((m) => m.Home) },
      {
        path: 'usuarios',
        canActivate: [roleGuard],
        data: { roles: ['SUPER_ADMIN', 'ADMIN'] },
        loadComponent: () => import('./pages/usuarios/usuarios').then((m) => m.Usuarios),
      },
      // Catálogos (CU-06 a 16, salvo el expediente): una sola pantalla genérica, configurada en pages/catalogos/configs.ts
      ...CATALOGOS.map((cfg) => ({
        path: cfg.ruta,
        canActivate: [roleGuard],
        data: { roles: cfg.rolesVer, config: cfg },
        loadComponent: () => import('./shared/crud-page').then((m) => m.CrudPage),
      })),
      // Expediente de estudiante (CU-17)
      ...['expediente', 'expediente/:id'].map((path) => ({
        path,
        canActivate: [roleGuard],
        data: { roles: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'] },
        loadComponent: () => import('./pages/expediente/expediente').then((m) => m.Expediente),
      })),
      // Finanzas (CU-18, 19, 20)
      {
        path: 'pagos',
        canActivate: [roleGuard],
        data: { roles: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'] },
        loadComponent: () => import('./pages/pagos/pagos').then((m) => m.Pagos),
      },
      {
        path: 'solvencias',
        canActivate: [roleGuard],
        data: { roles: ['SUPER_ADMIN', 'ADMIN', 'SECRETARIA'] },
        loadComponent: () => import('./pages/solvencias/solvencias').then((m) => m.Solvencias),
      },
      // Docencia (CU-21 a 24): solo el maestro, y solo sus cursos (el backend lo valida)
      ...['docencia', 'docencia/:id'].map((path) => ({
        path,
        canActivate: [roleGuard],
        data: { roles: ['MAESTRO'] },
        loadComponent: () =>
          path === 'docencia'
            ? import('./pages/docencia/mis-cursos').then((m) => m.MisCursos)
            : import('./pages/docencia/curso').then((m) => m.Curso),
      })),
      {
        path: 'sin-acceso',
        loadComponent: () => import('./pages/forbidden/forbidden').then((m) => m.Forbidden),
      },
    ],
  },

  { path: '**', loadComponent: () => import('./pages/not-found/not-found').then((m) => m.NotFound) },
];
