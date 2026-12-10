import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar } from '@angular/material/snack-bar';
import { HttpErrorResponse } from '@angular/common/http';
import { ActividadZona, DocenciaService } from '../../core/docencia.service';
import { mensajeError } from '../../core/http-error';
import { ConfirmDialog } from '../../shared/confirm-dialog';

/** CU-23: zona del curso. Actividades con punteo máximo y ponderación; las ponderaciones deben sumar 100. */
@Component({
  selector: 'app-zona',
  imports: [FormsModule, MatButtonModule, MatIconModule],
  styleUrl: './docencia.scss',
  template: `
    @if (error()) {
      <div class="error">{{ error() }}</div>
    }
    @if (!editable()) {
      <div class="aviso">El ciclo lectivo no está activo: la zona es de solo consulta.</div>
    } @else if (!definida()) {
      <div class="aviso">Aún no has definido la zona. Agrega las actividades; las ponderaciones deben sumar exactamente 100.</div>
    }
    <div class="tabla-contenedor">
      <div class="scroll">
        <table class="tabla">
          <thead>
            <tr><th>Actividad</th><th>Punteo máximo</th><th>Ponderación (%)</th><th>Notas</th><th></th></tr>
          </thead>
          <tbody>
            @for (a of filas(); track $index; let i = $index) {
              <tr>
                <td><input class="celda" [(ngModel)]="a.nombre" [disabled]="!editable()" maxlength="100" /></td>
                <td><input class="celda nota" type="number" min="0" step="0.01" [(ngModel)]="a.punteoMaximo" [disabled]="!editable()" /></td>
                <td><input class="celda nota" type="number" min="0" step="0.01" [(ngModel)]="a.ponderacion" (ngModelChange)="refrescar()" [disabled]="!editable()" /></td>
                <td>{{ a.notasRegistradas ?? 0 }}</td>
                <td>
                  @if (editable()) {
                    <button mat-icon-button (click)="quitar(i)" [disabled]="(a.notasRegistradas ?? 0) > 0"
                      [title]="(a.notasRegistradas ?? 0) > 0 ? 'Tiene notas registradas, no se puede quitar' : 'Quitar'">
                      <mat-icon>delete</mat-icon>
                    </button>
                  }
                </td>
              </tr>
            } @empty {
              <tr><td colspan="5" class="vacio">Sin actividades.</td></tr>
            }
          </tbody>
        </table>
      </div>
    </div>
    <div class="pie">
      <span>Suma de ponderaciones:
        <span class="suma" [class.ok]="suma() === 100" [class.mal]="suma() !== 100">{{ suma() }} / 100</span>
      </span>
      @if (editable()) {
        <span>
          <button mat-button (click)="agregar()"><mat-icon>add</mat-icon> Agregar actividad</button>
          <button mat-flat-button (click)="guardar()" [disabled]="guardando()">Guardar zona</button>
        </span>
      }
    </div>
  `,
})
export class Zona {
  private readonly api = inject(DocenciaService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  readonly id = input.required<number>();

  readonly filas = signal<ActividadZona[]>([]);
  readonly editable = signal(true);
  readonly definida = signal(false);
  readonly guardando = signal(false);
  readonly error = signal('');
  /** Se recalcula al guardar y al editar (las filas se editan por referencia, por eso se usa una versión). */
  private readonly version = signal(0);
  readonly suma = computed(() => {
    this.version();
    const s = this.filas().reduce((t, a) => t + (Number(a.ponderacion) || 0), 0);
    return Math.round(s * 100) / 100;
  });
  private original: ActividadZona[] = [];

  constructor() {
    effect(() => {
      this.id();
      this.cargar();
    });
  }

  refrescar(): void {
    this.version.update((v) => v + 1);
  }

  agregar(): void {
    this.filas.update((f) => [...f, { id: null, nombre: '', punteoMaximo: null, ponderacion: null, notasRegistradas: 0 }]);
  }

  quitar(i: number): void {
    this.filas.update((f) => f.filter((_, k) => k !== i));
  }

  private cargar(): void {
    this.api.zona(this.id()).subscribe({
      next: (r) => {
        this.error.set('');
        this.editable.set(r['editable']);
        this.definida.set(r['definida']);
        this.aplicar(r['actividades']);
      },
      error: (e) => this.error.set(mensajeError(e)),
    });
  }

  private aplicar(acts: ActividadZona[]): void {
    this.filas.set(acts.map((a) => ({ ...a })));
    this.original = acts.map((a) => ({ ...a }));
    this.version.update((v) => v + 1);
  }

  /** ¿Se cambió punteo o ponderación de una actividad que ya tiene notas? */
  private afectaNotas(): boolean {
    return this.filas().some((a) => {
      const o = this.original.find((x) => x.id != null && x.id === a.id);
      return o && (o.notasRegistradas ?? 0) > 0 && (Number(o.punteoMaximo) !== Number(a.punteoMaximo) || Number(o.ponderacion) !== Number(a.ponderacion));
    });
  }

  guardar(): void {
    if (this.afectaNotas()) {
      this.dialog
        .open(ConfirmDialog, {
          data: {
            titulo: 'Cambiar una actividad con notas',
            mensaje: 'Una actividad que ya tiene notas cambió su punteo o ponderación. Las notas finales se recalcularán. ¿Continuar?',
            confirmar: 'Sí, guardar',
          },
        })
        .afterClosed()
        .subscribe((ok) => ok && this.enviar(true));
    } else {
      this.enviar(false);
    }
  }

  private enviar(confirmar: boolean): void {
    const cuerpo = this.filas().map((a) => ({
      id: a.id ?? null,
      nombre: (a.nombre ?? '').trim(),
      punteoMaximo: a.punteoMaximo === null || a.punteoMaximo === ('' as unknown) ? null : Number(a.punteoMaximo),
      ponderacion: a.ponderacion === null || a.ponderacion === ('' as unknown) ? null : Number(a.ponderacion),
    }));
    this.guardando.set(true);
    this.api.guardarZona(this.id(), cuerpo, confirmar).subscribe({
      next: (r) => {
        this.guardando.set(false);
        this.error.set('');
        this.definida.set(r['definida']);
        this.aplicar(r['actividades']);
        this.snack.open('Zona guardada', 'Cerrar', { duration: 4000 });
      },
      error: (e: HttpErrorResponse) => {
        this.guardando.set(false);
        this.error.set(mensajeError(e));
      },
    });
  }
}
