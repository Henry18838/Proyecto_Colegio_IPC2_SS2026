import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Fila } from '../../core/crud';
import { DocenciaService } from '../../core/docencia.service';
import { mensajeError } from '../../core/http-error';

/** CU-21 Ver cursos y secciones asignadas. */
@Component({
  selector: 'app-mis-cursos',
  imports: [RouterLink, MatIconModule, MatProgressBarModule],
  styleUrl: './docencia.scss',
  template: `
    <div class="encabezado">
      <div>
        <h1>Mis cursos</h1>
        <p>Cursos y secciones que tienes asignados en el ciclo escolar activo.</p>
      </div>
    </div>
    @if (cargando()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (error()) {
      <div class="error">{{ error() }}</div>
    }
    @if (!cargando() && !error() && cursos().length === 0) {
      <div class="aviso">
        No tienes cursos asignados en el ciclo activo. Pide a administración que te asigne en «Maestros por curso»
        y que tu usuario esté vinculado a tu ficha de empleado.
      </div>
    }
    <div class="tarjetas">
      @for (c of cursos(); track c['asignacionId']) {
        <a class="tarjeta" [routerLink]="['/docencia', c['asignacionId']]">
          <strong>{{ c['curso'] }}</strong>
          <span class="sub">{{ c['grado'] }} · Sección {{ c['seccion'] }}</span>
          <span class="sub"><mat-icon inline>groups</mat-icon> {{ c['inscritos'] }} estudiantes</span>
        </a>
      }
    </div>
  `,
})
export class MisCursos {
  private readonly api = inject(DocenciaService);
  readonly cursos = signal<Fila[]>([]);
  readonly cargando = signal(true);
  readonly error = signal('');

  constructor() {
    this.api.misCursos().subscribe({
      next: (c) => {
        this.cursos.set(c);
        this.cargando.set(false);
      },
      error: (e) => {
        this.error.set(mensajeError(e));
        this.cargando.set(false);
      },
    });
  }
}
