import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, ElementRef, OnInit, inject, signal, viewChild } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { API_URL } from '../../core/config';
import { Fila } from '../../core/crud';
import { mensajeError } from '../../core/http-error';
import { imprimirDocumento } from '../../core/imprimir';

export const MESES = [
  'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
  'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre',
];

/**
 * CU-20: pide el comprobante al servidor. Si el pago no tenía, se emite con el siguiente número;
 * si ya existía, se muestra el mismo (reimpresión) sin generar otro.
 */
@Component({
  selector: 'app-comprobante-dialog',
  imports: [DatePipe, DecimalPipe, MatDialogModule, MatButtonModule, MatProgressBarModule],
  template: `
    <h2 mat-dialog-title>Comprobante de pago</h2>
    <mat-dialog-content>
      @if (cargando()) {
        <mat-progress-bar mode="indeterminate" />
      }
      @if (error()) {
        <div class="mensaje-error" role="alert">{{ error() }}</div>
      }
      @if (c(); as d) {
        @if (d['reimpreso']) {
          <p class="nota">Este pago ya tenía comprobante: se muestra el mismo número (reimpresión).</p>
        }
        <div #documento>
          <div class="encabezado">
            <div>
              <h1>Colegio · Code 'n Bugs</h1>
              <div class="muted">Comprobante de pago (factura)</div>
            </div>
            <div style="text-align: right">
              <div class="numero">No. {{ d['numero'] }}</div>
              <div class="muted">{{ d['fechaEmision'] | date: 'dd/MM/yyyy HH:mm' }}</div>
            </div>
          </div>
          <dl>
            <dt>Estudiante</dt>
            <dd>{{ d['estudianteCodigo'] }} · {{ d['estudiante'] }}</dd>
            @if (d['grado']) {
              <dt>Grado y sección</dt>
              <dd>{{ d['grado'] }} {{ d['seccion'] }} ({{ d['anio'] }})</dd>
            }
            <dt>Concepto</dt>
            <dd>{{ concepto(d) }}</dd>
            <dt>Fecha de pago</dt>
            <dd>{{ d['fechaPago'] | date: 'dd/MM/yyyy' }}</dd>
            @if (d['observaciones']) {
              <dt>Observaciones</dt>
              <dd>{{ d['observaciones'] }}</dd>
            }
          </dl>
          <div class="total">Total: Q {{ d['monto'] | number: '1.2-2' }}</div>
          <div class="sello">
            <div>Registrado por: {{ d['registradoPor'] }}</div>
            <div>Emitido por: {{ d['emitidoPor'] }}</div>
          </div>
        </div>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button [mat-dialog-close]="true">Cerrar</button>
      <button mat-flat-button (click)="imprimir()" [disabled]="!c()">Imprimir / guardar PDF</button>
    </mat-dialog-actions>
  `,
  styles: `
    .encabezado { display: flex; justify-content: space-between; border-bottom: 2px solid #111; padding-bottom: 10px; margin-bottom: 14px; gap: 24px; }
    h1 { font-size: 1.2rem; margin: 0; }
    .numero { font-size: 1.2rem; font-weight: 600; }
    .muted, .nota { color: #6b7280; font-size: 0.85rem; }
    dl { display: grid; grid-template-columns: 150px 1fr; gap: 6px 12px; margin: 0; }
    dt { color: #6b7280; }
    dd { margin: 0; }
    .total { margin-top: 14px; font-size: 1.15rem; font-weight: 600; text-align: right; }
    .sello { margin-top: 28px; display: flex; justify-content: space-between; gap: 16px; font-size: 0.85rem; color: #4b5563; }
    mat-dialog-content { min-width: min(560px, 80vw); }
  `,
})
export class ComprobanteDialog implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly data = inject<{ pagoId: number }>(MAT_DIALOG_DATA);
  private readonly documento = viewChild<ElementRef<HTMLElement>>('documento');

  readonly c = signal<Fila | null>(null);
  readonly cargando = signal(true);
  readonly error = signal('');

  ngOnInit(): void {
    this.http.post<Fila>(`${API_URL}/pagos/${this.data.pagoId}/comprobante`, {}).subscribe({
      next: (d) => {
        this.c.set(d);
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  concepto(d: Fila): string {
    if (d['concepto'] === 'INSCRIPCION') {
      return 'Inscripción';
    }
    if (d['concepto'] === 'COLEGIATURA') {
      return `Colegiatura de ${MESES[d['mes'] - 1] ?? 'mes ' + d['mes']}`;
    }
    return `Actividad: ${d['actividad']}`;
  }

  imprimir(): void {
    const el = this.documento()?.nativeElement;
    if (el) {
      imprimirDocumento(`Comprobante No. ${this.c()?.['numero']}`, el.innerHTML);
    }
  }
}
