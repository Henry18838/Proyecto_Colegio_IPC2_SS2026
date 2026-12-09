import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { AuthService } from '../../core/auth.service';
import { API_URL } from '../../core/config';
import { Fila, Opcion } from '../../core/crud';
import { mensajeError } from '../../core/http-error';
import { BuscarEstudiante } from '../../shared/buscar-estudiante';
import { ComprobanteDialog, MESES } from './comprobante-dialog';
import { PagoDialog } from './pago-dialog';

/**
 * CU-19 Registrar pago y CU-20 Emitir comprobante.
 * Se busca al estudiante, se ve su estado de cuenta (pagado y pendiente) y desde ahí se cobra
 * la inscripción, cada mes de colegiatura o una actividad.
 */
@Component({
  selector: 'app-pagos',
  imports: [DatePipe, DecimalPipe, MatButtonModule, MatIconModule, MatProgressBarModule, BuscarEstudiante],
  templateUrl: './pagos.html',
  styleUrl: './pagos.scss',
})
export class Pagos {
  private readonly http = inject(HttpClient);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly auth = inject(AuthService);

  readonly cuenta = signal<Fila | null>(null);
  readonly cargando = signal(false);
  readonly error = signal('');

  readonly puedeCobrar = computed(() => this.auth.tieneRol('SECRETARIA', 'SUPER_ADMIN'));

  elegirEstudiante(o: Opcion): void {
    this.cargar(Number(o.valor));
  }

  cargar(id: number): void {
    this.cargando.set(true);
    this.error.set('');
    this.http.get<Fila>(`${API_URL}/estado-cuenta/${id}`).subscribe({
      next: (c) => {
        this.cuenta.set(c);
        this.cargando.set(false);
      },
      error: (err) => {
        this.cuenta.set(null);
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  mes(n: number | null): string {
    return n ? (MESES[n - 1] ?? String(n)) : '';
  }

  concepto(p: Fila): string {
    switch (p['concepto']) {
      case 'INSCRIPCION':
        return 'Inscripción';
      case 'COLEGIATURA':
        return 'Colegiatura ' + this.mes(p['mes']);
      default:
        return 'Actividad: ' + p['actividad'];
    }
  }

  pagar(cargo: Fila): void {
    this.abrirPago({ concepto: cargo['concepto'], mes: cargo['mes'] ?? undefined, monto: Number(cargo['monto']) });
  }

  pagarActividad(): void {
    this.abrirPago({ concepto: 'ACTIVIDAD' });
  }

  private abrirPago(parcial: { concepto: 'INSCRIPCION' | 'COLEGIATURA' | 'ACTIVIDAD'; mes?: number; monto?: number }): void {
    const est = this.cuenta()?.['estudiante'];
    this.dialog
      .open(PagoDialog, { data: { estudianteId: est['id'], ...parcial }, autoFocus: 'first-tabbable' })
      .afterClosed()
      .subscribe((pagoId: number | null) => {
        if (!pagoId) {
          return;
        }
        this.cargar(est['id']);
        // CU-19 paso 6: el sistema ofrece emitir el comprobante.
        this.snack
          .open('Pago registrado', 'Emitir comprobante', { duration: 10000 })
          .onAction()
          .subscribe(() => this.comprobante(pagoId));
      });
  }

  comprobante(pagoId: number): void {
    this.dialog
      .open(ComprobanteDialog, { data: { pagoId } })
      .afterClosed()
      .subscribe(() => {
        const id = this.cuenta()?.['estudiante']['id'];
        if (id) {
          this.cargar(id);
        }
      });
  }
}
