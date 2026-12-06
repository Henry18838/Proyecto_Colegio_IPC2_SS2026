import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { mensajeError } from '../../core/http-error';

function coinciden(control: AbstractControl): ValidationErrors | null {
  const p1 = control.get('password')?.value;
  const p2 = control.get('confirmacion')?.value;
  return p1 && p2 && p1 !== p2 ? { noCoinciden: true } : null;
}

@Component({
  selector: 'app-reset-password',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatProgressBarModule,
  ],
  template: `
    <div class="contenedor">
      <mat-card class="tarjeta" appearance="outlined">
        @if (cargando()) {
          <mat-progress-bar mode="indeterminate" />
        }
        <mat-card-header>
          <mat-card-title>Nueva contraseña</mat-card-title>
          <mat-card-subtitle>Elige una contraseña de al menos 8 caracteres</mat-card-subtitle>
        </mat-card-header>
        <mat-card-content>
          @if (error()) {
            <div class="mensaje-error" role="alert">{{ error() }}</div>
          }
          @if (listo()) {
            <div class="mensaje-ok">Contraseña actualizada. Ya puedes iniciar sesión.</div>
            <a mat-flat-button class="boton" routerLink="/login">Ir al inicio de sesión</a>
          } @else if (!token) {
            <div class="mensaje-error">El enlace no es válido. Solicita uno nuevo.</div>
            <a class="volver" routerLink="/olvide-contrasena">Solicitar otro enlace</a>
          } @else {
            <form [formGroup]="form" (ngSubmit)="guardar()" novalidate>
              <mat-form-field appearance="outline">
                <mat-label>Nueva contraseña</mat-label>
                <input matInput type="password" formControlName="password" autocomplete="new-password" />
                @if (form.controls.password.hasError('required')) {
                  <mat-error>Ingresa la nueva contraseña</mat-error>
                } @else if (form.controls.password.hasError('minlength')) {
                  <mat-error>Debe tener al menos 8 caracteres</mat-error>
                }
              </mat-form-field>
              <mat-form-field appearance="outline">
                <mat-label>Confirmar contraseña</mat-label>
                <input matInput type="password" formControlName="confirmacion" autocomplete="new-password" />
                @if (form.controls.confirmacion.hasError('required')) {
                  <mat-error>Confirma la contraseña</mat-error>
                }
              </mat-form-field>
              @if (form.hasError('noCoinciden') && form.controls.confirmacion.touched) {
                <div class="mensaje-error">Las contraseñas no coinciden.</div>
              }
              <button mat-flat-button class="boton" type="submit" [disabled]="cargando()">Guardar contraseña</button>
            </form>
          }
        </mat-card-content>
      </mat-card>
    </div>
  `,
  styles: `
    .contenedor { min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 16px; box-sizing: border-box; }
    .tarjeta { width: 100%; max-width: 420px; }
    mat-card-header { padding: 24px 16px 8px; }
    mat-card-content { padding: 16px 24px; }
    .boton { width: 100%; height: 48px; }
    .volver { display: block; text-align: center; margin-top: 12px; font-size: 0.9rem; }
  `,
})
export class ResetPassword {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);

  readonly token = this.route.snapshot.queryParamMap.get('token') ?? '';
  readonly cargando = signal(false);
  readonly error = signal('');
  readonly listo = signal(false);

  readonly form = this.fb.nonNullable.group(
    {
      password: ['', [Validators.required, Validators.minLength(8)]],
      confirmacion: ['', [Validators.required]],
    },
    { validators: coinciden },
  );

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.cargando.set(true);
    this.error.set('');
    this.auth.restablecer(this.token, this.form.getRawValue().password).subscribe({
      next: () => {
        this.listo.set(true);
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }
}
