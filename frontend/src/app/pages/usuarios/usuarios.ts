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
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { mensajeError } from '../../core/http-error';
import {
  ROLES_ADMINISTRATIVOS,
  ROLES_OPERATIVOS,
  ROL_LABEL,
  Rol,
  Usuario,
} from '../../core/models';
import { UsuariosService } from '../../core/usuarios.service';
import { ConfirmDialog } from '../../shared/confirm-dialog';
import { UsuarioForm } from '../usuario-form/usuario-form';

@Component({
  selector: 'app-usuarios',
  imports: [
    ReactiveFormsModule,
    MatTableModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    MatTooltipModule,
  ],
  templateUrl: './usuarios.html',
  styleUrl: './usuarios.scss',
})
export class Usuarios implements OnInit {
  private readonly api = inject(UsuariosService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);

  readonly columnas = ['nombre', 'username', 'email', 'rol', 'estado', 'acciones'];

  readonly usuarios = signal<Usuario[]>([]);
  readonly total = signal(0);
  readonly cargando = signal(false);
  readonly error = signal('');
  readonly pagina = signal(0);
  readonly tamano = signal(10);

  readonly busqueda = new FormControl('', { nonNullable: true });
  readonly filtroRol = new FormControl('', { nonNullable: true });
  readonly filtroEstado = new FormControl('', { nonNullable: true });

  /** Super Admin asigna cualquier rol (CU-04); Admin solo los operativos (CU-05). */
  readonly rolesAsignables = computed<Rol[]>(() =>
    this.auth.rol() === 'SUPER_ADMIN' ? [...ROLES_ADMINISTRATIVOS, ...ROLES_OPERATIVOS] : ROLES_OPERATIVOS,
  );

  ngOnInit(): void {
    this.busqueda.valueChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.filtrar());
    this.cargar();
  }

  etiqueta(rol: Rol): string {
    return ROL_LABEL[rol];
  }

  /** Un Admin no puede editar ni desactivar a Admin/Super Admin (solo el Super Admin). */
  puedeGestionar(u: Usuario): boolean {
    return this.auth.rol() === 'SUPER_ADMIN' || !ROLES_ADMINISTRATIVOS.includes(u.rol);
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
    const estado = this.filtroEstado.value;
    this.api
      .listar({
        page: this.pagina(),
        size: this.tamano(),
        q: this.busqueda.value.trim(),
        rol: this.filtroRol.value,
        activo: estado === '' ? null : estado === 'true',
      })
      .subscribe({
        next: (p) => {
          this.usuarios.set(p.items);
          this.total.set(p.total);
          this.cargando.set(false);
        },
        error: (err) => {
          this.error.set(mensajeError(err));
          this.cargando.set(false);
        },
      });
  }

  abrirFormulario(usuario: Usuario | null): void {
    this.dialog
      .open(UsuarioForm, { data: { usuario, roles: this.rolesAsignables() }, autoFocus: 'first-tabbable' })
      .afterClosed()
      .subscribe((guardado) => {
        if (guardado) {
          this.snack.open(usuario ? 'Usuario actualizado' : 'Usuario creado', 'Cerrar', { duration: 3000 });
          this.cargar();
        }
      });
  }

  cambiarEstado(u: Usuario): void {
    const activar = !u.activo;
    this.dialog
      .open(ConfirmDialog, {
        data: {
          titulo: activar ? 'Activar usuario' : 'Desactivar usuario',
          mensaje: activar
            ? `¿Activar a ${u.nombre}? Podrá iniciar sesión de nuevo.`
            : `¿Desactivar a ${u.nombre}? No podrá iniciar sesión, pero su historial se conserva.`,
          confirmar: activar ? 'Activar' : 'Desactivar',
        },
      })
      .afterClosed()
      .subscribe((ok) => {
        if (!ok) {
          return;
        }
        this.api.cambiarEstado(u.id, activar).subscribe({
          next: () => {
            this.snack.open(activar ? 'Usuario activado' : 'Usuario desactivado', 'Cerrar', { duration: 3000 });
            this.cargar();
          },
          error: (err) => this.snack.open(mensajeError(err), 'Cerrar', { duration: 6000 }),
        });
      });
  }
}
