import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ActivatedRoute, Router } from '@angular/router';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { AccionDef, ColumnaDef, CrudConfig, FiltroDef, Fila, Opcion } from '../core/crud';
import { CrudService } from '../core/crud.service';
import { mensajeError } from '../core/http-error';
import { ConfirmDialog } from './confirm-dialog';
import { CrudFormDialog } from './crud-form-dialog';

/**
 * Pantalla genérica de catálogo: lista paginada con búsqueda y filtros, crear, editar,
 * activar/desactivar y acciones extra. Todo sale de la configuración que trae la ruta
 * (route.data['config']), por eso un módulo nuevo solo necesita su configuración.
 */
@Component({
  selector: 'app-crud-page',
  imports: [
    ReactiveFormsModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    MatTooltipModule,
  ],
  templateUrl: './crud-page.html',
  styleUrl: './crud-page.scss',
})
export class CrudPage implements OnInit {
  private readonly api = inject(CrudService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);
  private readonly router = inject(Router);

  readonly cfg = inject(ActivatedRoute).snapshot.data['config'] as CrudConfig;

  readonly filas = signal<Fila[]>([]);
  readonly total = signal(0);
  readonly cargando = signal(false);
  readonly error = signal('');
  readonly pagina = signal(0);
  readonly tamano = signal(10);

  readonly busqueda = new FormControl('', { nonNullable: true });
  readonly filtroEstado = new FormControl('', { nonNullable: true });
  readonly filtrosCtl: Record<string, FormControl<string>> = Object.fromEntries(
    (this.cfg.filtros ?? []).map((f) => [f.clave, new FormControl('', { nonNullable: true })]),
  );

  /** Opciones de los filtros que vienen de la API (año lectivo, nivel, grado...). */
  readonly opcionesFiltro = signal<Record<string, Opcion[]>>({});

  readonly puedeEscribir = computed(() => this.auth.tieneRol(...this.cfg.puedeEscribir));

  ngOnInit(): void {
    this.busqueda.valueChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.filtrar());
    for (const f of this.cfg.filtros ?? []) {
      if (f.fuente) {
        this.api.opciones(f.fuente).subscribe({
          next: (ops) => this.opcionesFiltro.update((o) => ({ ...o, [f.clave]: ops })),
        });
      }
    }
    this.cargar();
  }

  opcionesDe(f: FiltroDef): Opcion[] {
    return f.opciones ?? this.opcionesFiltro()[f.clave] ?? [];
  }

  filtrar(): void {
    this.pagina.set(0);
    this.cargar();
  }

  cambiarPagina(e: PageEvent): void {
    this.pagina.set(e.pageIndex);
    this.tamano.set(e.pageSize);
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set('');
    const filtros: Record<string, string> = {};
    for (const f of this.cfg.filtros ?? []) {
      filtros[f.clave] = String(this.filtrosCtl[f.clave].value ?? '');
    }
    const estado = this.filtroEstado.value;
    this.api
      .listar(this.cfg.ruta, {
        page: this.pagina(),
        size: this.tamano(),
        q: this.busqueda.value.trim(),
        activo: estado === '' ? null : estado === 'true',
        filtros,
      })
      .subscribe({
        next: (p) => {
          this.filas.set(p.items);
          this.total.set(p.total);
          this.cargando.set(false);
        },
        error: (err) => {
          this.error.set(mensajeError(err));
          this.cargando.set(false);
        },
      });
  }

  /** Texto que se muestra en una celda según el tipo de columna. */
  texto(fila: Fila, col: ColumnaDef): string {
    const v = fila[col.clave];
    if (v === null || v === undefined || v === '') {
      return '—';
    }
    switch (col.tipo) {
      case 'fecha': {
        const [anio, mes, dia] = String(v).split('-');
        return `${dia}/${mes}/${anio}`;
      }
      case 'moneda':
        return (
          'Q ' + Number(v).toLocaleString('es-GT', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
        );
      case 'opcion':
        return col.opciones?.find((o) => o.valor === v)?.etiqueta ?? String(v);
      case 'booleano':
        return v ? (col.etiquetaSi ?? 'Sí') : (col.etiquetaNo ?? 'No');
      default:
        return String(v);
    }
  }

  puedeEditar(fila: Fila): boolean {
    if (this.cfg.sinEdicion) {
      return false;
    }
    return !this.cfg.editable || this.cfg.editable(fila);
  }

  verExpediente(fila: Fila): void {
    this.router.navigate(['/expediente', fila['id']]);
  }

  accionVisible(a: AccionDef, fila: Fila): boolean {
    return !a.mostrarSi || a.mostrarSi(fila);
  }

  abrirFormulario(fila: Fila | null): void {
    this.dialog
      .open(CrudFormDialog, { data: { cfg: this.cfg, fila }, autoFocus: 'first-tabbable' })
      .afterClosed()
      .subscribe((guardado) => {
        if (guardado) {
          this.snack.open(fila ? 'Cambios guardados' : (this.cfg.mensajeCreado ?? 'Registro creado'), 'Cerrar', {
            duration: fila || !this.cfg.mensajeCreado ? 3000 : 8000,
          });
          this.cargar();
        }
      });
  }

  cambiarEstado(fila: Fila): void {
    const activar = !fila['activo'];
    this.confirmar(
      activar ? 'Activar registro' : 'Desactivar registro',
      activar
        ? '¿Activar este registro?'
        : '¿Desactivar este registro? No se elimina: su historial se conserva.',
      activar ? 'Activar' : 'Desactivar',
      () =>
        this.api.cambiarEstado(this.cfg.ruta, fila['id'], activar).subscribe({
          next: () => this.exito(activar ? 'Registro activado' : 'Registro desactivado'),
          error: (err) => this.snack.open(mensajeError(err), 'Cerrar', { duration: 6000 }),
        }),
    );
  }

  ejecutarAccion(a: AccionDef, fila: Fila): void {
    const ejecutar = () =>
      this.api.accion(this.cfg.ruta, fila['id'], a.ruta).subscribe({
        next: (r) => this.exito(r?.['mensaje'] ?? 'Listo: ' + a.etiqueta.toLowerCase(), !!r?.['mensaje']),
        error: (err) => this.snack.open(mensajeError(err), 'Cerrar', { duration: 6000 }),
      });
    if (a.confirmar) {
      this.confirmar(a.etiqueta, a.confirmar, 'Continuar', ejecutar);
    } else {
      ejecutar();
    }
  }

  /** Quita una fila de una tabla de relación (currículo, asignaciones) tras confirmar. */
  quitarFila(fila: Fila): void {
    const q = this.cfg.quitar;
    if (!q) {
      return;
    }
    this.confirmar('Quitar registro', q.confirmar, 'Quitar', () =>
      this.api.quitar(this.cfg.ruta, fila['id']).subscribe({
        next: () => this.exito('Registro quitado'),
        error: (err) => this.snack.open(mensajeError(err), 'Cerrar', { duration: 6000 }),
      }),
    );
  }

  private exito(mensaje: string, largo = false): void {
    this.snack.open(mensaje, 'Cerrar', { duration: largo ? 10000 : 3000 });
    this.cargar();
  }

  private confirmar(titulo: string, mensaje: string, confirmar: string, siConfirma: () => void): void {
    this.dialog
      .open(ConfirmDialog, { data: { titulo, mensaje, confirmar } })
      .afterClosed()
      .subscribe((ok) => {
        if (ok) {
          siConfirma();
        }
      });
  }
}
