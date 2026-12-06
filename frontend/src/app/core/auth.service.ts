import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, of, tap } from 'rxjs';
import { API_URL } from './config';
import { LoginResponse, Rol, Usuario } from './models';

const TOKEN_KEY = 'colegio_token';
const USER_KEY = 'colegio_usuario';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly _usuario = signal<Usuario | null>(this.leerUsuarioGuardado());

  readonly usuario = this._usuario.asReadonly();
  readonly rol = computed<Rol | null>(() => this._usuario()?.rol ?? null);

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${API_URL}/auth/login`, { username, password }).pipe(
      tap((resp) => {
        localStorage.setItem(TOKEN_KEY, resp.token);
        localStorage.setItem(USER_KEY, JSON.stringify(resp.usuario));
        this._usuario.set(resp.usuario);
      }),
    );
  }

  /** Solicita el enlace de recuperación (la respuesta es siempre genérica). */
  olvideContrasena(identifier: string): Observable<{ mensaje: string; devLink?: string }> {
    return this.http.post<{ mensaje: string; devLink?: string }>(`${API_URL}/auth/forgot`, { identifier });
  }

  restablecer(token: string, password: string): Observable<{ mensaje: string }> {
    return this.http.post<{ mensaje: string }>(`${API_URL}/auth/reset`, { token, password });
  }

  /** Cierra la sesión: avisa al servidor (sin esperar), borra el token y va al login. */
  logout(): void {
    this.http
      .post(`${API_URL}/auth/logout`, {})
      .pipe(catchError(() => of(null)))
      .subscribe();
    this.limpiar();
    this.router.navigate(['/login']);
  }

  /** Lo usa el interceptor cuando el servidor responde 401 (token vencido o usuario desactivado). */
  sesionExpirada(): void {
    this.limpiar();
    this.router.navigate(['/login'], { queryParams: { expirada: 1 } });
  }

  limpiar(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    this._usuario.set(null);
  }

  token(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  /** true si hay token y todavía no ha vencido (lee el campo exp del JWT). */
  sesionVigente(): boolean {
    const token = this.token();
    if (!token || !this._usuario()) {
      return false;
    }
    try {
      const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
      return typeof payload.exp === 'number' && payload.exp * 1000 > Date.now();
    } catch {
      return false;
    }
  }

  tieneRol(...roles: Rol[]): boolean {
    const rol = this.rol();
    return rol !== null && roles.includes(rol);
  }

  private leerUsuarioGuardado(): Usuario | null {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? (JSON.parse(raw) as Usuario) : null;
    } catch {
      return null;
    }
  }
}
