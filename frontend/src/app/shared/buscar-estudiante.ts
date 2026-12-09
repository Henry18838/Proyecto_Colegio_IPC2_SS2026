import { Component, DestroyRef, OnInit, inject, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatAutocompleteModule, MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { FuenteOpciones, Opcion } from '../core/crud';
import { CrudService } from '../core/crud.service';

const FUENTE: FuenteOpciones = { ruta: 'estudiantes', etiquetas: ['codigo', 'nombres', 'apellidos'] };

/** Campo para buscar un estudiante por nombre o código. Avisa con (elegido) cuando se selecciona uno. */
@Component({
  selector: 'app-buscar-estudiante',
  imports: [ReactiveFormsModule, MatAutocompleteModule, MatFormFieldModule, MatInputModule, MatIconModule],
  template: `
    <mat-form-field appearance="outline" class="buscar">
      <mat-label>Buscar estudiante</mat-label>
      <input matInput [formControl]="control" [matAutocomplete]="auto" autocomplete="off" />
      <mat-icon matSuffix>search</mat-icon>
      <mat-autocomplete #auto="matAutocomplete" [displayWith]="mostrar" (optionSelected)="elegir($event)">
        @for (o of sugerencias(); track o.valor) {
          <mat-option [value]="o">{{ o.etiqueta }}</mat-option>
        } @empty {
          <mat-option disabled>No se encontraron estudiantes</mat-option>
        }
      </mat-autocomplete>
    </mat-form-field>
  `,
  styles: `
    .buscar { width: 100%; max-width: 520px; }
  `,
})
export class BuscarEstudiante implements OnInit {
  private readonly api = inject(CrudService);
  private readonly destroyRef = inject(DestroyRef);

  readonly elegido = output<Opcion>();
  readonly control = new FormControl<string | Opcion>('', { nonNullable: true });
  readonly sugerencias = signal<Opcion[]>([]);

  readonly mostrar = (o: Opcion | string | null): string =>
    o !== null && typeof o === 'object' ? o.etiqueta : (o ?? '');

  ngOnInit(): void {
    this.buscar('');
    this.control.valueChanges
      .pipe(debounceTime(250), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe((v) => {
        if (typeof v === 'string') {
          this.buscar(v);
        }
      });
  }

  private buscar(texto: string): void {
    this.api.opciones(FUENTE, { q: texto.trim() }).subscribe({ next: (ops) => this.sugerencias.set(ops) });
  }

  elegir(e: MatAutocompleteSelectedEvent): void {
    this.elegido.emit(e.option.value as Opcion);
  }
}
