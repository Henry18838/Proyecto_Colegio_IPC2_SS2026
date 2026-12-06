import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { mensajeError } from '../../core/http-error';
import { ROL_LABEL, Rol, Usuario } from '../../core/models';
import { UsuariosService } from '../../core/usuarios.service';

export interface UsuarioFormData {
  usuario: Usuario | null;
  /** Roles que el usuario actual puede asignar. */
  roles: Rol[];
}

@Component({
  selector: 'app-usuario-form',
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatProgressBarModule,
  ],
  template: `
    <h2 mat-dialog-title>{{ data.usuario ? 'Editar usuario' : 'Nuevo usuario' }}</h2>
    @if (guardando()) {
      <mat-progress-bar mode="indeterminate" />
    }
    <form [formGroup]="form" (ngSubmit)="guardar()" novalidate>
      <mat-dialog-content class="contenido">
        @if (error()) {
          <div class="mensaje-error" role="alert">{{ error() }}</div>
        }

        <mat-form-field appearance="outline">
          <mat-label>Nombre completo</mat-label>
          <input matInput formControlName="nombre" />
          @if (form.controls.nombre.hasError('required')) {
            <mat-error>El nombre es obligatorio</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Usuario</mat-label>
          <input matInput formControlName="username" autocomplete="off" />
          @if (form.controls.username.hasError('required')) {
            <mat-error>El usuario es obligatorio</mat-error>
          } @else if (form.controls.username.hasError('pattern')) {
            <mat-error>3 a 50 caracteres: letras, números, . _ -</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Correo</mat-label>
          <input matInput type="email" formControlName="email" autocomplete="off" />
          @if (form.controls.email.hasError('required')) {
            <mat-error>El correo es obligatorio</mat-error>
          } @else if (form.controls.email.hasError('email')) {
            <mat-error>El correo no tiene un formato válido</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Rol</mat-label>
          <mat-select formControlName="rol">
            @for (r of data.roles; track r) {
              <mat-option [value]="r">{{ etiqueta(r) }}</mat-option>
            }
          </mat-select>
          @if (form.controls.rol.hasError('required')) {
            <mat-error>Selecciona un rol</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>{{ data.usuario ? 'Nueva contraseña (opcional)' : 'Contraseña inicial' }}</mat-label>
          <input matInput type="password" formControlName="password" autocomplete="new-password" />
          @if (form.controls.password.hasError('required')) {
            <mat-error>La contraseña es obligatoria</mat-error>
          } @else if (form.controls.password.hasError('minlength')) {
            <mat-error>Debe tener al menos 8 caracteres</mat-error>
          }
        </mat-form-field>
      </mat-dialog-content>

      <mat-dialog-actions align="end">
        <button mat-button type="button" [mat-dialog-close]="false">Cancelar</button>
        <button mat-flat-button type="submit" [disabled]="guardando()">Guardar</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    .contenido { display: flex; flex-direction: column; min-width: min(420px, 80vw); padding-top: 8px; }
  `,
})
export class UsuarioForm {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(UsuariosService);
  private readonly ref = inject(MatDialogRef<UsuarioForm, boolean>);
  readonly data = inject<UsuarioFormData>(MAT_DIALOG_DATA);

  readonly guardando = signal(false);
  readonly error = signal('');

  readonly form = this.fb.nonNullable.group({
    nombre: [this.data.usuario?.nombre ?? '', [Validators.required]],
    username: [
      this.data.usuario?.username ?? '',
      [Validators.required, Validators.pattern(/^[A-Za-z0-9._-]{3,50}$/)],
    ],
    email: [this.data.usuario?.email ?? '', [Validators.required, Validators.email]],
    rol: [(this.data.usuario?.rol ?? '') as Rol | '', [Validators.required]],
    password: [
      '',
      this.data.usuario ? [Validators.minLength(8)] : [Validators.required, Validators.minLength(8)],
    ],
  });

  etiqueta(rol: Rol): string {
    return ROL_LABEL[rol];
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const datos = {
      nombre: v.nombre.trim(),
      username: v.username.trim(),
      email: v.email.trim(),
      rol: v.rol as Rol,
      password: v.password || undefined,
    };

    this.guardando.set(true);
    this.error.set('');
    const peticion = this.data.usuario
      ? this.api.actualizar(this.data.usuario.id, datos)
      : this.api.crear(datos);

    peticion.subscribe({
      next: () => this.ref.close(true),
      error: (err) => {
        this.error.set(mensajeError(err));
        this.guardando.set(false);
      },
    });
  }
}
