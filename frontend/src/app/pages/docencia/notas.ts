import { DecimalPipe } from '@angular/common';
import { Component, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Fila } from '../../core/crud';
import { DocenciaService } from '../../core/docencia.service';
import { mensajeError } from '../../core/http-error';

/** CU-24: registro de notas por actividad. La nota final se calcula con la zona (no se guarda). */
@Component({
  selector: 'app-notas',
  imports: [FormsModule, DecimalPipe, MatButtonModule],
  styleUrl: './docencia.scss',
  template: `
    @if (error()) {
      <div class="error">{{ error() }}</div>
    }
    @if (!zonaDefinida()) {
      <div class="aviso">Primero define la zona del curso (pestaña «Zona») para poder ingresar notas.</div>
    } @else {
      @if (!editable()) {
        <div class="aviso">El ciclo lectivo no está activo: las notas son de solo consulta.</div>
      }
      <div class="barra">
        <label>Actividad
          <select class="celda" [ngModel]="actividadId()" (ngModelChange)="actividadId.set(+$event)">
            @for (a of actividades(); track a['id']) {
              <option [ngValue]="a['id']">{{ a['nombre'] }} (máx. {{ a['punteoMaximo'] }}, {{ a['ponderacion'] }}%)</option>
            }
          </select>
        </label>
      </div>
      <div class="tabla-contenedor">
        <div class="scroll">
          <table class="tabla">
            <thead><tr><th>Código</th><th>Estudiante</th><th class="num">Nota (0 – {{ maximo() }})</th><th class="num">Nota final</th></tr></thead>
            <tbody>
              @for (e of estudiantes(); track e['id']) {
                <tr>
                  <td>{{ e['codigo'] }}</td>
                  <td>{{ e['nombre'] }}</td>
                  <td class="num">
                    <input class="celda nota" type="number" min="0" step="0.01" [max]="maximo()" [disabled]="!editable()"
                      [ngModel]="valores()[e['id'] + '|' + actividadId()]" (ngModelChange)="poner(e['id'], $event)" />
                  </td>
                  <td class="num">{{ e['notaFinal'] === null ? '—' : (e['notaFinal'] | number: '1.2-2') }}</td>
                </tr>
              } @empty {
                <tr><td colspan="4" class="vacio">No hay estudiantes inscritos.</td></tr>
              }
            </tbody>
          </table>
        </div>
      </div>
      @if (editable()) {
        <div class="pie">
          <span>Las casillas vacías no se guardan.</span>
          <button mat-flat-button (click)="guardar()" [disabled]="guardando()">Guardar notas de la actividad</button>
        </div>
      }
    }
  `,
})
export class Notas {
  private readonly api = inject(DocenciaService);
  private readonly snack = inject(MatSnackBar);
  readonly id = input.required<number>();

  readonly zonaDefinida = signal(false);
  readonly editable = signal(true);
  readonly actividades = signal<Fila[]>([]);
  readonly estudiantes = signal<Fila[]>([]);
  readonly actividadId = signal(0);
  /** clave "estudianteId|actividadId" → nota digitada */
  readonly valores = signal<Record<string, number | null>>({});
  readonly guardando = signal(false);
  readonly error = signal('');

  constructor() {
    effect(() => {
      this.id();
      this.cargar();
    });
  }

  maximo(): number | string {
    return this.actividades().find((a) => a['id'] === this.actividadId())?.['punteoMaximo'] ?? '';
  }

  poner(estudianteId: number, v: number | string | null): void {
    const n = v === null || v === '' ? null : Number(v);
    this.valores.update((m) => ({ ...m, [estudianteId + '|' + this.actividadId()]: n }));
  }

  private cargar(): void {
    this.api.notas(this.id()).subscribe({
      next: (r) => {
        this.error.set('');
        this.zonaDefinida.set(r['zonaDefinida']);
        this.editable.set(r['editable']);
        this.actividades.set(r['actividades']);
        this.estudiantes.set(r['estudiantes']);
        const m: Record<string, number | null> = {};
        for (const e of r['estudiantes'] as Fila[]) {
          for (const [act, nota] of Object.entries(e['notas'] ?? {})) {
            m[e['id'] + '|' + act] = nota as number;
          }
        }
        this.valores.set(m);
        const actual = this.actividadId();
        if (!(r['actividades'] as Fila[]).some((a) => a['id'] === actual)) {
          this.actividadId.set(r['actividades'][0]?.['id'] ?? 0);
        }
      },
      error: (e) => this.error.set(mensajeError(e)),
    });
  }

  guardar(): void {
    const act = this.actividadId();
    const notas = this.estudiantes().map((e) => ({ estudianteId: e['id'] as number, nota: this.valores()[e['id'] + '|' + act] ?? null }));
    this.guardando.set(true);
    this.api.guardarNotas(this.id(), act, notas).subscribe({
      next: () => {
        this.guardando.set(false);
        this.snack.open('Notas guardadas', 'Cerrar', { duration: 4000 });
        this.cargar();
      },
      error: (e) => {
        this.guardando.set(false);
        this.error.set(mensajeError(e));
      },
    });
  }
}
