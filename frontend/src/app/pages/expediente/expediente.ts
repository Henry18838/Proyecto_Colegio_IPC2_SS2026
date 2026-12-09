import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatAutocompleteModule, MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTabsModule } from '@angular/material/tabs';
import { ActivatedRoute, Router } from '@angular/router';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { API_URL } from '../../core/config';
import { Fila, FuenteOpciones, Opcion } from '../../core/crud';
import { CrudService } from '../../core/crud.service';
import { mensajeError } from '../../core/http-error';
import { ConfirmDialog } from '../../shared/confirm-dialog';
import { CrudFormDialog } from '../../shared/crud-form-dialog';
import { ENCARGADOS_CFG } from '../catalogos/configs';

interface DatosExpediente {
  estudiante: Fila;
  encargados: Fila[];
  inscripciones: Fila[];
  pagos: Fila[];
  notas: Fila[];
}

const BUSQUEDA: FuenteOpciones = { ruta: 'estudiantes', etiquetas: ['codigo', 'nombres', 'apellidos'] };

const ETIQUETA_CONCEPTO: Record<string, string> = {
  INSCRIPCION: 'Inscripción',
  COLEGIATURA: 'Colegiatura',
  ACTIVIDAD: 'Actividad',
};
const ETIQUETA_ESTADO: Record<string, string> = { ACTIVO: 'Activo', INACTIVO: 'Inactivo', GRADUADO: 'Graduado' };

/**
 * CU-17 Consultar expediente: se busca al estudiante por nombre o código y se navega entre
 * sus secciones. Un estudiante Inactivo o Graduado se consulta en modo solo lectura.
 */
@Component({
  selector: 'app-expediente',
  imports: [
    ReactiveFormsModule,
    DatePipe,
    DecimalPipe,
    MatAutocompleteModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
    MatTabsModule,
  ],
  templateUrl: './expediente.html',
  styleUrl: './expediente.scss',
})
export class Expediente implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly api = inject(CrudService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);

  readonly buscador = new FormControl<string | Opcion>('', { nonNullable: true });
  readonly sugerencias = signal<Opcion[]>([]);
  readonly datos = signal<DatosExpediente | null>(null);
  readonly cargando = signal(false);
  readonly error = signal('');

  /** Inactivo o Graduado: solo se consulta. */
  readonly soloLectura = computed(() => this.datos()?.estudiante['estado'] !== 'ACTIVO');
  readonly estadoTexto = computed(() => ETIQUETA_ESTADO[this.datos()?.estudiante['estado']] ?? '');

  readonly mostrarOpcion = (o: Opcion | string | null): string =>
    o !== null && typeof o === 'object' ? o.etiqueta : (o ?? '');

  ngOnInit(): void {
    this.buscarSugerencias('');
    this.buscador.valueChanges
      .pipe(debounceTime(250), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe((v) => {
        if (typeof v === 'string') {
          this.buscarSugerencias(v);
        }
      });

    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((p) => {
      const id = p.get('id');
      if (id) {
        this.cargar(Number(id));
      } else {
        this.datos.set(null);
      }
    });
  }

  private buscarSugerencias(texto: string): void {
    this.api.opciones(BUSQUEDA, { q: texto.trim() }).subscribe({
      next: (ops) => this.sugerencias.set(ops),
    });
  }

  elegir(e: MatAutocompleteSelectedEvent): void {
    const o = e.option.value as Opcion;
    this.router.navigate(['/expediente', o.valor]);
  }

  cargar(id: number): void {
    this.cargando.set(true);
    this.error.set('');
    this.http.get<DatosExpediente>(`${API_URL}/expediente/${id}`).subscribe({
      next: (d) => {
        this.datos.set(d);
        this.cargando.set(false);
      },
      error: (err) => {
        this.datos.set(null);
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }

  concepto(c: string): string {
    return ETIQUETA_CONCEPTO[c] ?? c;
  }

  genero(g: string): string {
    return g === 'M' ? 'Masculino' : g === 'F' ? 'Femenino' : '—';
  }

  // ---------------- encargados ----------------

  agregarEncargado(): void {
    this.abrirEncargado(null);
  }

  editarEncargado(fila: Fila): void {
    this.abrirEncargado(fila);
  }

  private abrirEncargado(fila: Fila | null): void {
    const est = this.datos()?.estudiante;
    if (!est) {
      return;
    }
    this.dialog
      .open(CrudFormDialog, {
        data: { cfg: ENCARGADOS_CFG, fila, fijos: { estudianteId: est['id'] } },
        autoFocus: 'first-tabbable',
      })
      .afterClosed()
      .subscribe((guardado) => {
        if (guardado) {
          this.snack.open(fila ? 'Cambios guardados' : 'Encargado registrado', 'Cerrar', { duration: 3000 });
          this.cargar(est['id']);
        }
      });
  }

  quitarEncargado(fila: Fila): void {
    const est = this.datos()?.estudiante;
    this.dialog
      .open(ConfirmDialog, {
        data: {
          titulo: 'Quitar encargado',
          mensaje: `¿Quitar a ${fila['nombre']} de los encargados del estudiante?`,
          confirmar: 'Quitar',
        },
      })
      .afterClosed()
      .subscribe((ok) => {
        if (ok && est) {
          this.api.quitar('encargados', fila['id']).subscribe({
            next: () => this.cargar(est['id']),
            error: (err) => this.snack.open(mensajeError(err), 'Cerrar', { duration: 6000 }),
          });
        }
      });
  }
}
