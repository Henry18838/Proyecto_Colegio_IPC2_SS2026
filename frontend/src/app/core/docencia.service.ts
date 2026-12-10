import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './config';
import { Fila } from './crud';

export interface ActividadZona {
  id?: number | null;
  nombre: string;
  punteoMaximo: number | null;
  ponderacion: number | null;
  notasRegistradas?: number;
}

/** Llamadas del módulo de docencia (CU-21 a 24). El backend valida que el curso sea del maestro. */
@Injectable({ providedIn: 'root' })
export class DocenciaService {
  private readonly http = inject(HttpClient);
  private readonly base = `${API_URL}/docencia`;

  misCursos(): Observable<Fila[]> {
    return this.http.get<Fila[]>(`${this.base}/mis-cursos`);
  }

  nomina(id: number, page: number, size: number): Observable<Fila> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Fila>(`${this.base}/asignaciones/${id}/nomina`, { params });
  }

  asistencia(id: number, fecha?: string): Observable<Fila> {
    let params = new HttpParams();
    if (fecha) {
      params = params.set('fecha', fecha);
    }
    return this.http.get<Fila>(`${this.base}/asignaciones/${id}/asistencia`, { params });
  }

  guardarAsistencia(id: number, fecha: string, registros: { estudianteId: number; estado: string }[]): Observable<Fila> {
    return this.http.put<Fila>(`${this.base}/asignaciones/${id}/asistencia`, { fecha, registros });
  }

  zona(id: number): Observable<Fila> {
    return this.http.get<Fila>(`${this.base}/asignaciones/${id}/zona`);
  }

  guardarZona(id: number, actividades: ActividadZona[], confirmar: boolean): Observable<Fila> {
    return this.http.put<Fila>(`${this.base}/asignaciones/${id}/zona`, { actividades, confirmar });
  }

  notas(id: number): Observable<Fila> {
    return this.http.get<Fila>(`${this.base}/asignaciones/${id}/notas`);
  }

  guardarNotas(id: number, actividadId: number, notas: { estudianteId: number; nota: number | null }[]): Observable<Fila> {
    return this.http.put<Fila>(`${this.base}/asignaciones/${id}/notas`, { actividadId, notas });
  }
}
