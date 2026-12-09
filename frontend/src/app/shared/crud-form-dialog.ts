import { Component, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialog, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { CampoDef, CrudConfig, Fila, Opcion } from '../core/crud';
import { CrudService } from '../core/crud.service';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { mensajeError } from '../core/http-error';
import { ConfirmDialog } from './confirm-dialog';

export interface CrudFormData {
  cfg: CrudConfig;
  /** null = crear un registro nuevo. */
  fila: Fila | null;
  /** Valores que se agregan siempre al guardar (por ejemplo, el estudiante de un encargado). */
  fijos?: Fila;
}

/** El buscador exige elegir una opción de la lista, no solo escribir texto. */
const opcionElegida: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const v = control.value;
  return v !== null && typeof v === 'object' ? null : { opcionElegida: true };
};

function mayorQue(limite: number): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const v = control.value;
    if (v === '' || v === null || v === undefined) {
      return null;
    }
    return Number(v) > limite ? null : { mayorQue: true };
  };
}

/** Formulario de crear/editar construido a partir de la lista de campos de la configuración. */
@Component({
  selector: 'app-crud-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatAutocompleteModule,
    MatButtonModule,
    MatProgressBarModule,
  ],
  template: `
    <h2 mat-dialog-title>{{ data.fila ? 'Editar' : 'Nuevo registro' }}: {{ cfg.titulo }}</h2>
    @if (guardando()) {
      <mat-progress-bar mode="indeterminate" />
    }
    <form [formGroup]="form" (ngSubmit)="guardar()" novalidate>
      <mat-dialog-content class="contenido">
        @if (error()) {
          <div class="mensaje-error" role="alert">{{ error() }}</div>
        }

        @for (c of cfg.campos; track c.clave) {
          <mat-form-field appearance="outline" [floatLabel]="c.tipo === 'fecha' ? 'always' : 'auto'">
            <mat-label>{{ c.etiqueta }}{{ c.requerido ? ' *' : '' }}</mat-label>
            @switch (c.tipo) {
              @case ('textarea') {
                <textarea matInput rows="2" [formControlName]="c.clave"></textarea>
              }
              @case ('numero') {
                <input matInput type="number" step="1" [formControlName]="c.clave" />
              }
              @case ('decimal') {
                <input matInput type="number" step="0.01" [formControlName]="c.clave" />
              }
              @case ('fecha') {
                <input matInput type="date" [formControlName]="c.clave" />
              }
              @case ('buscador') {
                <input matInput type="text" [formControlName]="c.clave" [matAutocomplete]="auto" autocomplete="off" />
                <mat-autocomplete #auto="matAutocomplete" [displayWith]="mostrarOpcion">
                  @for (o of opcionesDe(c); track o.valor) {
                    <mat-option [value]="o">{{ o.etiqueta }}</mat-option>
                  } @empty {
                    <mat-option disabled>No hay resultados</mat-option>
                  }
                </mat-autocomplete>
              }
              @case ('seleccion') {
                <mat-select [formControlName]="c.clave">
                  @if (!c.requerido) {
                    <mat-option value="">Sin especificar</mat-option>
                  }
                  @for (o of opcionesDe(c); track o.valor) {
                    <mat-option [value]="o.valor">{{ o.etiqueta }}</mat-option>
                  }
                </mat-select>
              }
              @case ('opcion') {
                <mat-select [formControlName]="c.clave">
                  @if (!c.requerido) {
                    <mat-option value="">Sin especificar</mat-option>
                  }
                  @for (o of c.opciones ?? []; track o.valor) {
                    <mat-option [value]="o.valor">{{ o.etiqueta }}</mat-option>
                  }
                </mat-select>
              }
              @default {
                <input matInput type="text" [formControlName]="c.clave" autocomplete="off" />
              }
            }
            @if (c.ayuda) {
              <mat-hint>{{ c.ayuda }}</mat-hint>
            }
            <mat-error>{{ mensajeCampo(c) }}</mat-error>
          </mat-form-field>
        }
      </mat-dialog-content>

      <mat-dialog-actions align="end">
        <button mat-button type="button" [mat-dialog-close]="false">Cancelar</button>
        <button mat-flat-button type="submit" [disabled]="guardando()">Guardar</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    .contenido { display: flex; flex-direction: column; min-width: min(460px, 80vw); padding-top: 8px; }
  `,
})
export class CrudFormDialog {
  private readonly api = inject(CrudService);
  private readonly ref = inject(MatDialogRef<CrudFormDialog, boolean>);
  private readonly dialog = inject(MatDialog);
  readonly data = inject<CrudFormData>(MAT_DIALOG_DATA);

  readonly cfg = this.data.cfg;
  readonly guardando = signal(false);
  readonly error = signal('');
  readonly form: FormGroup = this.crearFormulario();
  /** Opciones de las listas que vienen de la API, por clave de campo. */
  readonly opcionesApi = signal<Record<string, Opcion[]>>({});

  constructor() {
    for (const c of this.cfg.campos) {
      if (c.tipo === 'buscador' && c.fuente) {
        this.cargarOpciones(c);
        this.form
          .get(c.clave)
          ?.valueChanges.pipe(debounceTime(250), distinctUntilChanged(), takeUntilDestroyed())
          .subscribe((texto) => {
            if (typeof texto === 'string') {
              this.buscar(c, texto);
            }
          });
        continue;
      }
      if (c.tipo !== 'seleccion' || !c.fuente) {
        continue;
      }
      if (this.data.fila && c.soloAlCrear) {
        this.form.get(c.clave)?.disable();
      }
      const dep = c.fuente.dependeDe;
      if (!dep) {
        this.cargarOpciones(c);
        continue;
      }
      // Lista dependiente: se recarga cada vez que cambia el campo del que depende.
      const origen = this.form.get(dep.campo);
      this.cargarOpciones(c);
      origen?.valueChanges.subscribe(() => {
        this.form.get(c.clave)?.setValue('');
        this.cargarOpciones(c);
      });
    }
  }

  private cargarOpciones(c: CampoDef): void {
    const fuente = c.fuente!;
    const extra: Record<string, string> = {};
    if (fuente.dependeDe) {
      const valor = this.form.get(fuente.dependeDe.campo)?.value;
      if (valor === '' || valor === null || valor === undefined) {
        this.opcionesApi.update((o) => ({ ...o, [c.clave]: [] }));
        return;
      }
      extra[fuente.dependeDe.param] = String(valor);
    }
    this.api.opciones(fuente, extra).subscribe({
      next: (ops) => this.opcionesApi.update((o) => ({ ...o, [c.clave]: ops })),
      error: (err) => this.error.set(mensajeError(err)),
    });
  }

  private buscar(c: CampoDef, texto: string): void {
    this.api.opciones(c.fuente!, { q: texto.trim() }).subscribe({
      next: (ops) => this.opcionesApi.update((o) => ({ ...o, [c.clave]: ops })),
    });
  }

  readonly mostrarOpcion = (o: Opcion | string | null): string =>
    o !== null && typeof o === 'object' ? o.etiqueta : (o ?? '');

  opcionesDe(c: CampoDef): Opcion[] {
    return this.opcionesApi()[c.clave] ?? c.opciones ?? [];
  }

  private crearFormulario(): FormGroup {
    const controles: Record<string, FormControl> = {};
    for (const c of this.cfg.campos) {
      const validadores: ValidatorFn[] = [];
      if (c.requerido) {
        validadores.push(Validators.required);
      }
      if (c.max) {
        validadores.push(Validators.maxLength(c.max));
      }
      if (c.min !== undefined) {
        validadores.push(Validators.min(c.min));
      }
      if (c.mayorQue !== undefined) {
        validadores.push(mayorQue(c.mayorQue));
      }
      if (c.email) {
        validadores.push(Validators.email);
      }
      if (c.tipo === 'buscador') {
        validadores.push(opcionElegida);
      }
      let inicial = this.data.fila ? this.data.fila[c.clave] : c.porDefecto;
      if (typeof inicial === 'boolean') {
        inicial = String(inicial);
      }
      controles[c.clave] = new FormControl(inicial ?? '', validadores);
    }
    return new FormGroup(controles);
  }

  mensajeCampo(c: CampoDef): string {
    const e = this.form.get(c.clave)?.errors;
    if (!e) {
      return '';
    }
    if (e['required']) {
      return 'Este campo es obligatorio';
    }
    if (e['maxlength']) {
      return `Máximo ${c.max} caracteres`;
    }
    if (e['email']) {
      return 'El correo no tiene un formato válido';
    }
    if (e['min']) {
      return `Debe ser mayor o igual a ${c.min}`;
    }
    if (e['opcionElegida']) {
      return 'Escribe para buscar y elige una opción de la lista';
    }
    if (e['mayorQue']) {
      return `Debe ser mayor que ${c.mayorQue}`;
    }
    return 'El valor no es válido';
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const datos: Fila = {};
    for (const c of this.cfg.campos) {
      const v = this.form.get(c.clave)?.value;
      if (c.tipo === 'buscador') {
        datos[c.clave] = v !== null && typeof v === 'object' ? v.valor : null;
      } else if (v === '' || v === null || v === undefined) {
        datos[c.clave] = null;
      } else if (c.tipo === 'numero' || c.tipo === 'decimal') {
        datos[c.clave] = Number(v);
      } else {
        datos[c.clave] = typeof v === 'string' ? v.trim() : v;
      }
    }

    if (this.data.fila && this.cfg.confirmarEdicion) {
      this.dialog
        .open(ConfirmDialog, {
          data: { titulo: 'Confirmar cambio', mensaje: this.cfg.confirmarEdicion, confirmar: 'Reemplazar' },
        })
        .afterClosed()
        .subscribe((ok) => {
          if (ok) {
            this.enviar(datos);
          }
        });
      return;
    }
    this.enviar(datos);
  }

  private enviar(datosForm: Fila): void {
    const datos = { ...datosForm, ...(this.data.fijos ?? {}) };
    this.guardando.set(true);
    this.error.set('');
    const peticion = this.data.fila
      ? this.api.actualizar(this.cfg.ruta, this.data.fila['id'], datos)
      : this.api.crear(this.cfg.ruta, datos);

    peticion.subscribe({
      next: () => this.ref.close(true),
      error: (err) => {
        this.error.set(mensajeError(err));
        this.guardando.set(false);
      },
    });
  }
}
