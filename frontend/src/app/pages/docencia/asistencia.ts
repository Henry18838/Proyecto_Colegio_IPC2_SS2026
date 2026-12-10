import { Component, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Fila } from '../../core/crud';
import { DocenciaService } from '../../core/docencia.service';
import { mensajeError } from '../../core/http-error';

function hoy(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

/** CU-22: asistencia diaria. Por defecto todos PRESENTE; se marcan las excepciones. */
@Component({
  selector: 'app-asistencia',
  imports: [FormsModule, MatButtonModule, MatButtonToggleModule],
  styleUrl: './docencia.scss',
  template: `
    <div class="barra">
      <label>Fecha
        <input type="date" class="celda" [ngModel]="fecha()" (ngModelChange)="cambiarFecha($event)" [max]="maxima" />
      </label>
      @if (yaRegistrada()) {
        <span class="suma ok">Asistencia ya registrada: puedes corregirla y guardar de nuevo.</span>
      }
    </div>
    @if (error()) {
      <div class="error">{{ error() }}</div>
    }
    @if (!cicloActivo()) {
      <div class="aviso">El ciclo lectivo no está activo: la asistencia es de solo consulta.</div>
    }
    <div class="tabla-contenedor">
      <div class="scroll">
        <table class="tabla">
          <thead><tr><th>Código</th><th>Estudiante</th><th>Estado</th></tr></thead>
          <tbody>
            @for (e of estudiantes(); track e['id']) {
              <tr>
                <td>{{ e['codigo'] }}</td>
                <td>{{ e['nombre'] }}</td>
                <td>
                  <mat-button-toggle-group [value]="estados()[e['id']]" (change)="marcar(e['id'], $event.value)" [disabled]="!cicloActivo()">
                    <mat-button-toggle value="PRESENTE">Presente</mat-button-toggle>
                    <mat-button-toggle value="AUSENTE">Ausente</mat-button-toggle>
                    <mat-button-toggle value="EXCUSA">Excusa</mat-button-toggle>
                  </mat-button-toggle-group>
                </td>
              </tr>
            } @empty {
              <tr><td colspan="3" class="vacio">No hay estudiantes inscritos en esta sección.</td></tr>
            }
          </tbody>
        </table>
      </div>
    </div>
    <div class="pie">
      <span>Presentes: {{ contar('PRESENTE') }} · Ausentes: {{ contar('AUSENTE') }} · Excusas: {{ contar('EXCUSA') }}</span>
      <button mat-flat-button (click)="guardar()" [disabled]="guardando() || !cicloActivo() || estudiantes().length === 0">Guardar asistencia</button>
    </div>
  `,
})
export class Asistencia {
  private readonly api = inject(DocenciaService);
  private readonly snack = inject(MatSnackBar);
  readonly id = input.required<number>();

  readonly maxima = hoy();
  readonly fecha = signal(hoy());
  readonly estudiantes = signal<Fila[]>([]);
  readonly estados = signal<Record<number, string>>({});
  readonly yaRegistrada = signal(false);
  readonly cicloActivo = signal(true);
  readonly guardando = signal(false);
  readonly error = signal('');

  constructor() {
    effect(() => {
      this.id();
      this.cargar();
    });
  }

  cambiarFecha(f: string): void {
    if (f) {
      this.fecha.set(f);
      this.cargar();
    }
  }

  marcar(estudianteId: number, estado: string): void {
    this.estados.update((m) => ({ ...m, [estudianteId]: estado }));
  }

  contar(estado: string): number {
    return Object.values(this.estados()).filter((v) => v === estado).length;
  }

  private cargar(): void {
    this.api.asistencia(this.id(), this.fecha()).subscribe({
      next: (r) => {
        this.error.set('');
        this.estudiantes.set(r['estudiantes']);
        this.yaRegistrada.set(r['yaRegistrada']);
        this.cicloActivo.set(r['cicloActivo']);
        const m: Record<number, string> = {};
        for (const e of r['estudiantes'] as Fila[]) {
          m[e['id']] = e['estado'] ?? 'PRESENTE';
        }
        this.estados.set(m);
      },
      error: (e) => this.error.set(mensajeError(e)),
    });
  }

  guardar(): void {
    const registros = this.estudiantes().map((e) => ({ estudianteId: e['id'] as number, estado: this.estados()[e['id']] }));
    this.guardando.set(true);
    this.api.guardarAsistencia(this.id(), this.fecha(), registros).subscribe({
      next: () => {
        this.guardando.set(false);
        this.error.set('');
        this.yaRegistrada.set(true);
        this.snack.open('Asistencia guardada', 'Cerrar', { duration: 4000 });
      },
      error: (e) => {
        this.guardando.set(false);
        this.error.set(mensajeError(e));
      },
    });
  }
}
