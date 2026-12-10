import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTabsModule } from '@angular/material/tabs';
import { map } from 'rxjs';
import { Fila } from '../../core/crud';
import { Asistencia } from './asistencia';
import { Nomina } from './nomina';
import { Notas } from './notas';
import { Zona } from './zona';

/** Detalle de un curso asignado: nómina, asistencia, zona y notas (CU-21 a 24). */
@Component({
  selector: 'app-curso',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatTabsModule, Nomina, Asistencia, Zona, Notas],
  styleUrl: './docencia.scss',
  template: `
    <div class="encabezado">
      <div>
        <h1>{{ info()['curso'] ?? 'Curso' }}</h1>
        <p>{{ info()['grado'] }} · Sección {{ info()['seccion'] }}</p>
      </div>
      <a mat-button routerLink="/docencia"><mat-icon>arrow_back</mat-icon> Mis cursos</a>
    </div>
    <mat-tab-group animationDuration="0ms">
      <mat-tab label="Nómina">
        <ng-template matTabContent><div class="pestana"><app-nomina [id]="id()" (cargado)="info.set($event)" /></div></ng-template>
      </mat-tab>
      <mat-tab label="Asistencia">
        <ng-template matTabContent><div class="pestana"><app-asistencia [id]="id()" /></div></ng-template>
      </mat-tab>
      <mat-tab label="Zona">
        <ng-template matTabContent><div class="pestana"><app-zona [id]="id()" /></div></ng-template>
      </mat-tab>
      <mat-tab label="Notas">
        <ng-template matTabContent><div class="pestana"><app-notas [id]="id()" /></div></ng-template>
      </mat-tab>
    </mat-tab-group>
  `,
})
export class Curso {
  private readonly route = inject(ActivatedRoute);
  readonly id = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { initialValue: 0 });
  readonly info = signal<Fila>({});
}
