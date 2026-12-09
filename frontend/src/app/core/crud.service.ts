import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { API_URL } from './config';
import { Fila, FuenteOpciones, Opcion } from './crud';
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

  quitar(ruta: string, id: number): Observable<unknown> {
    return this.http.delete(`${API_URL}/${ruta}/${id}`);
  }

  /** Opciones para una lista desplegable: pide los registros activos y arma valor y etiqueta. */
  opciones(fuente: FuenteOpciones, extra: Record<string, string> = {}): Observable<Opcion[]> {
    const clave = fuente.valor ?? 'id';
    const { q, ...resto } = extra;
    return this.listar(fuente.ruta, {
      page: 0,
      size: 100,
      activo: true,
      q,
      filtros: { ...(fuente.filtros ?? {}), ...resto },
    }).pipe(
      map((p) =>
        p.items.map((f) => ({
          valor: f[clave],
          etiqueta: fuente.formato
            ? fuente.formato(f)
            : fuente.etiquetas
                .map((k) => f[k])
                .filter((v) => v !== null && v !== undefined && v !== '')
                .join(' · '),
        })),
      ),
    );
  }
}
