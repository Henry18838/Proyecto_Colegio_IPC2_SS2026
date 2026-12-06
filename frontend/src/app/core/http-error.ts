import { HttpErrorResponse } from '@angular/common/http';

/** Convierte un error HTTP en un mensaje legible para el usuario. */
export function mensajeError(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'No se pudo conectar con el servidor. Verifica que Tomcat y MySQL estén en marcha.';
    }
    const mensaje = err.error?.mensaje;
    if (typeof mensaje === 'string' && mensaje.length > 0) {
      return mensaje;
    }
    if (err.status === 403) {
      return 'No tienes permiso para realizar esta acción.';
    }
  }
  return 'Ocurrió un error inesperado. Intenta de nuevo.';
}
