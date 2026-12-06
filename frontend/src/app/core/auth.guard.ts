import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Rol } from './models';

/** Exige sesión iniciada y vigente. */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.sesionVigente()) {
    return true;
  }
  auth.limpiar();
  return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
};

/** Exige que el rol del usuario esté en route.data['roles']. */
export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const roles = route.data['roles'] as Rol[] | undefined;
  if (!roles || roles.length === 0 || auth.tieneRol(...roles)) {
    return true;
  }
  return router.createUrlTree(['/sin-acceso']);
};

/** Para el login y la recuperación: si ya hay sesión, va directo al inicio. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.sesionVigente() ? router.createUrlTree(['/inicio']) : true;
};
