import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './config';
import { Fila } from './crud';
import { Page } from './models';

export interface FiltroCrud {
  page: number;
  size: number;
  q?: string;
  activo?: boolean | null;
  filtros?: Record<string, string>;
}

/** Cliente HTTP genérico para los catálogos: sirve para cualquier ruta CRUD de la API. */
@Injectable({ providedIn: 'root' })
export class CrudService {
  private readonly http = inject(HttpClient);

  listar(ruta: string, f: FiltroCrud): Observable<Page<Fila>> {
    let params = new HttpParams().set('page', f.page).set('size', f.size);
    if (f.q) {
      params = params.set('q', f.q);
    }
    if (f.activo !== null && f.activo !== undefined) {
      params = params.set('activo', f.activo);
    }
    for (const [clave, valor] of Object.entries(f.filtros ?? {})) {
      if (valor) {
        params = params.set(clave, valor);
      }
    }
    return this.http.get<Page<Fila>>(`${API_URL}/${ruta}`, { params });
  }

  crear(ruta: string, datos: Fila): Observable<Fila> {
    return this.http.post<Fila>(`${API_URL}/${ruta}`, datos);
  }

  actualizar(ruta: string, id: number, datos: Fila): Observable<Fila> {
    return this.http.put<Fila>(`${API_URL}/${ruta}/${id}`, datos);
  }

  cambiarEstado(ruta: string, id: number, activo: boolean): Observable<Fila> {
    return this.http.put<Fila>(`${API_URL}/${ruta}/${id}/estado`, { activo });
  }

  accion(ruta: string, id: number, accion: string): Observable<Fila> {
    return this.http.put<Fila>(`${API_URL}/${ruta}/${id}/${accion}`, {});
  }
}
