import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { AuthService } from '../../core/auth.service';
import { API_URL } from '../../core/config';
import { Fila, Opcion } from '../../core/crud';
import { mensajeError } from '../../core/http-error';
import { BuscarEstudiante } from '../../shared/buscar-estudiante';
import { SolvenciaDialog } from './solvencia-dialog';

/**
 * CU-18 Generar solvencia: se elige al estudiante y el servidor verifica los pagos exigibles.
 * Con saldo pendiente muestra el monto adeudado y no emite nada.
 */
@Component({
  selector: 'app-solvencias',
  imports: [DatePipe, DecimalPipe, MatButtonModule, MatIconModule, MatProgressBarModule, BuscarEstudiante],
  templateUrl: './solvencias.html',
  styleUrl: './solvencias.scss',
})
export class Solvencias {
  private readonly http = inject(HttpClient);
  private readonly dialog = inject(MatDialog);
  private readonly auth = inject(AuthService);

  readonly cuenta = signal<Fila | null>(null);
  readonly historial = signal<Fila[]>([]);
  readonly cargando = signal(false);
  readonly error = signal('');
  readonly mensaje = signal('');

  readonly puedeEmitir = computed(() => this.auth.tieneRol('SECRETARIA', 'SUPER_ADMIN'));

  elegirEstudiante(o: Opcion): void {
    this.cargar(Number(o.valor));
  }

  private cargar(id: number): void {
    this.cargando.set(true);
    this.error.set('');
    this.mensaje.set('');
    this.http.get<Fila>(`${API_URL}/estado-cuenta/${id}`).subscribe({
      next: (c) => {
        this.cuenta.set(c);
        this.cargando.set(false);
        this.cargarHistorial(id);
      },
      error: (err) => {
        this.cuenta.set(null);
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  private cargarHistorial(id: number): void {
    this.http
      .get<Fila[]>(`${API_URL}/solvencias`, { params: new HttpParams().set('estudianteId', id) })
      .subscribe({ next: (h) => this.historial.set(h) });
  }

  generar(): void {
    const id = this.cuenta()?.['estudiante'].id;
    this.error.set('');
    this.mensaje.set('');
    this.http.post<Fila>(`${API_URL}/solvencias`, { estudianteId: id }).subscribe({
      next: (s) => {
        this.cargarHistorial(id);
        this.ver(s);
      },
      // Con saldo pendiente el servidor responde con el monto adeudado.
      error: (err) => this.error.set(mensajeError(err)),
    });
  }

  ver(solvencia: Fila): void {
    this.dialog.open(SolvenciaDialog, { data: solvencia });
  }

  /** Reabre una solvencia ya emitida desde el historial. */
  reimprimir(folio: number): void {
    this.http.get<Fila>(`${API_URL}/solvencias/${folio}`).subscribe({
      next: (s) => this.ver(s),
      error: (err) => this.error.set(mensajeError(err)),
    });
  }
}
