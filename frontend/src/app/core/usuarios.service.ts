import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './config';
import { Page, Usuario, UsuarioForm } from './models';

export interface FiltroUsuarios {
  page: number;
  size: number;
  q?: string;
  rol?: string;
  activo?: boolean | null;
}

@Injectable({ providedIn: 'root' })
export class UsuariosService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/usuarios`;

  listar(f: FiltroUsuarios): Observable<Page<Usuario>> {
    let params = new HttpParams().set('page', f.page).set('size', f.size);
    if (f.q) {
      params = params.set('q', f.q);
    }
    if (f.rol) {
      params = params.set('rol', f.rol);
    }
    if (f.activo !== null && f.activo !== undefined) {
      params = params.set('activo', f.activo);
    }
    return this.http.get<Page<Usuario>>(this.url, { params });
  }

  crear(datos: UsuarioForm): Observable<Usuario> {
    return this.http.post<Usuario>(this.url, datos);
  }

  actualizar(id: number, datos: UsuarioForm): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.url}/${id}`, datos);
  }

  cambiarEstado(id: number, activo: boolean): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.url}/${id}/estado`, { activo });
  }
}
