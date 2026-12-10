import { Component, effect, inject, input, output, signal } from '@angular/core';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { Fila } from '../../core/crud';
import { DocenciaService } from '../../core/docencia.service';
import { mensajeError } from '../../core/http-error';

/** CU-21: nómina de estudiantes inscritos en la sección, paginada. */
@Component({
  selector: 'app-nomina',
  imports: [MatPaginatorModule],
  styleUrl: './docencia.scss',
  template: `
    @if (error()) {
      <div class="error">{{ error() }}</div>
    }
    <div class="tabla-contenedor">
      <div class="scroll">
        <table class="tabla">
          <thead><tr><th>#</th><th>Código</th><th>Apellidos</th><th>Nombres</th></tr></thead>
          <tbody>
            @for (e of items(); track e['id']; let i = $index) {
              <tr><td>{{ pagina * tamano + i + 1 }}</td><td>{{ e['codigo'] }}</td><td>{{ e['apellidos'] }}</td><td>{{ e['nombres'] }}</td></tr>
            } @empty {
              <tr><td colspan="4" class="vacio">No hay estudiantes inscritos en esta sección.</td></tr>
            }
          </tbody>
        </table>
      </div>
      <mat-paginator [length]="total()" [pageSize]="tamano" [pageIndex]="pagina" [pageSizeOptions]="[10, 25, 50]" (page)="cambiar($event)" />
    </div>
  `,
})
export class Nomina {
  private readonly api = inject(DocenciaService);
  readonly id = input.required<number>();
  readonly cargado = output<Fila>();

  readonly items = signal<Fila[]>([]);
  readonly total = signal(0);
  readonly error = signal('');
  pagina = 0;
  tamano = 10;

  constructor() {
    effect(() => {
      this.id();
      this.pagina = 0;
      this.cargar();
    });
  }

  cambiar(e: PageEvent): void {
    this.pagina = e.pageIndex;
    this.tamano = e.pageSize;
    this.cargar();
  }

  private cargar(): void {
    this.api.nomina(this.id(), this.pagina, this.tamano).subscribe({
      next: (r) => {
        this.items.set(r['pagina'].items);
        this.total.set(r['pagina'].total);
        this.error.set('');
        this.cargado.emit(r);
      },
      error: (e) => this.error.set(mensajeError(e)),
    });
  }
}
