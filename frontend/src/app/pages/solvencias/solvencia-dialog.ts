import { DatePipe } from '@angular/common';
import { Component, ElementRef, inject, viewChild } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { Fila } from '../../core/crud';
import { imprimirDocumento } from '../../core/imprimir';

/** CU-18: constancia de solvencia con fecha y usuario que la emite; se imprime o se guarda como PDF. */
@Component({
  selector: 'app-solvencia-dialog',
  imports: [DatePipe, MatDialogModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>Solvencia</h2>
    <mat-dialog-content>
      <div #documento>
        <div class="encabezado">
          <div>
            <h1>Colegio · Code 'n Bugs</h1>
            <div class="muted">Constancia de solvencia</div>
          </div>
          <div style="text-align: right">
            <div class="numero">Folio {{ s['folio'] }}</div>
            <div class="muted">{{ s['fechaEmision'] | date: 'dd/MM/yyyy HH:mm' }}</div>
          </div>
        </div>
        <p>
          Se hace constar que el estudiante <strong>{{ s['estudiante'] }}</strong> (código
          {{ s['estudianteCodigo'] }}), inscrito en <strong>{{ s['grado'] }} {{ s['seccion'] }}</strong> del
          ciclo {{ s['anio'] }}, se encuentra <strong>solvente</strong> en todos los pagos exigibles a la fecha de
          emisión de este documento.
        </p>
        <div class="sello">
          <div>Emitida por: {{ s['emitidaPor'] }}</div>
          <div>Fecha: {{ s['fechaEmision'] | date: 'dd/MM/yyyy' }}</div>
        </div>
      </div>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button [mat-dialog-close]="true">Cerrar</button>
      <button mat-flat-button (click)="imprimir()">Imprimir / guardar PDF</button>
    </mat-dialog-actions>
  `,
  styles: `
    .encabezado { display: flex; justify-content: space-between; border-bottom: 2px solid #111; padding-bottom: 10px; margin-bottom: 14px; gap: 24px; }
    h1 { font-size: 1.2rem; margin: 0; }
    .numero { font-size: 1.1rem; font-weight: 600; }
    .muted { color: #6b7280; font-size: 0.85rem; }
    p { line-height: 1.6; }
    .sello { margin-top: 28px; display: flex; justify-content: space-between; gap: 16px; font-size: 0.85rem; color: #4b5563; }
    mat-dialog-content { min-width: min(560px, 80vw); }
  `,
})
export class SolvenciaDialog {
  readonly s = inject<Fila>(MAT_DIALOG_DATA);
  private readonly documento = viewChild<ElementRef<HTMLElement>>('documento');

  imprimir(): void {
    const el = this.documento()?.nativeElement;
    if (el) {
      imprimirDocumento(`Solvencia folio ${this.s['folio']}`, el.innerHTML);
    }
  }
}
