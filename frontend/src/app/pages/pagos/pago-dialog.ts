import { HttpClient } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { API_URL } from '../../core/config';
import { Fila } from '../../core/crud';
import { CrudService } from '../../core/crud.service';
import { mensajeError } from '../../core/http-error';
import { MESES } from './comprobante-dialog';

export interface PagoData {
  estudianteId: number;
  concepto: 'INSCRIPCION' | 'COLEGIATURA' | 'ACTIVIDAD';
  mes?: number;
  /** Monto que corresponde según la cuota del grado (el pago debe ser exacto). */
  monto?: number;
}

/** CU-19: confirma concepto, mes o actividad y el monto exacto antes de registrar el pago. */
@Component({
  selector: 'app-pago-dialog',
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatProgressBarModule,
  ],
  template: `
    <h2 mat-dialog-title>Registrar pago: {{ titulo }}</h2>
    @if (guardando()) {
      <mat-progress-bar mode="indeterminate" />
    }
    <form [formGroup]="form" (ngSubmit)="guardar()" novalidate>
      <mat-dialog-content class="contenido">
        @if (error()) {
          <div class="mensaje-error" role="alert">{{ error() }}</div>
        }
        @if (data.concepto === 'ACTIVIDAD') {
          <mat-form-field appearance="outline">
            <mat-label>Actividad *</mat-label>
            <mat-select formControlName="actividadId" (selectionChange)="elegirActividad($event.value)">
              @for (a of actividades(); track a['id']) {
                <mat-option [value]="a['id']">{{ a['nombre'] }} (Q {{ a['costo'] }})</mat-option>
              }
            </mat-select>
            <mat-error>Elige una actividad</mat-error>
          </mat-form-field>
        }
        <mat-form-field appearance="outline">
          <mat-label>Monto (Q) *</mat-label>
          <input matInput type="number" step="0.01" formControlName="monto" />
          <mat-hint>Debe ser el monto exacto de la cuota</mat-hint>
          <mat-error>El monto debe ser mayor que 0</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Observaciones</mat-label>
          <input matInput type="text" formControlName="observaciones" maxlength="200" />
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" [mat-dialog-close]="null">Cancelar</button>
        <button mat-flat-button type="submit" [disabled]="guardando()">Registrar pago</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    .contenido { display: flex; flex-direction: column; min-width: min(420px, 80vw); padding-top: 8px; }
  `,
})
export class PagoDialog implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly api = inject(CrudService);
  private readonly ref = inject(MatDialogRef<PagoDialog, number | null>);
  readonly data = inject<PagoData>(MAT_DIALOG_DATA);

  readonly guardando = signal(false);
  readonly error = signal('');
  readonly actividades = signal<Fila[]>([]);

  readonly form = new FormGroup({
    actividadId: new FormControl<number | null>(null),
    monto: new FormControl<number | null>(this.data.monto ?? null, [Validators.required, Validators.min(0.01)]),
    observaciones: new FormControl(''),
  });

  get titulo(): string {
    switch (this.data.concepto) {
      case 'INSCRIPCION':
        return 'Inscripción';
      case 'COLEGIATURA':
        return `Colegiatura de ${MESES[(this.data.mes ?? 1) - 1]}`;
      default:
        return 'Actividad';
    }
  }

  ngOnInit(): void {
    if (this.data.concepto === 'ACTIVIDAD') {
      this.form.controls.actividadId.addValidators(Validators.required);
      this.api.listar('actividades', { page: 0, size: 100, activo: true }).subscribe({
        next: (p) => this.actividades.set(p.items),
        error: (err) => this.error.set(mensajeError(err)),
      });
    }
  }

  /** Al elegir la actividad, el monto se llena con su costo (se puede revisar antes de confirmar). */
  elegirActividad(id: number): void {
    const a = this.actividades().find((x) => x['id'] === id);
    if (a) {
      this.form.controls.monto.setValue(Number(a['costo']));
    }
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.guardando.set(true);
    this.error.set('');
    this.http
      .post<{ id: number }>(`${API_URL}/pagos`, {
        estudianteId: this.data.estudianteId,
        concepto: this.data.concepto,
        mes: this.data.mes ?? null,
        actividadId: v.actividadId,
        monto: v.monto,
        observaciones: v.observaciones?.trim() || null,
      })
      .subscribe({
        next: (r) => this.ref.close(r.id),
        error: (err) => {
          this.error.set(mensajeError(err));
          this.guardando.set(false);
        },
      });
  }
}
