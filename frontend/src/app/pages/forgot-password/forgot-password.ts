import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { mensajeError } from '../../core/http-error';

@Component({
  selector: 'app-forgot-password',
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
          <mat-card-title>Recuperar contraseña</mat-card-title>
          <mat-card-subtitle>Te enviaremos un enlace a tu correo registrado</mat-card-subtitle>
        </mat-card-header>
        <mat-card-content>
          @if (error()) {
            <div class="mensaje-error" role="alert">{{ error() }}</div>
          }
          @if (mensaje()) {
            <div class="mensaje-ok">{{ mensaje() }}</div>
          }
          @if (devLink()) {
            <div class="dev">
              <strong>Modo demostración:</strong> como no hay servidor de correo configurado, usa este enlace:
              <a [href]="devLink()">{{ devLink() }}</a>
            </div>
          }

          <form [formGroup]="form" (ngSubmit)="enviar()" novalidate>
            <mat-form-field appearance="outline">
              <mat-label>Usuario o correo</mat-label>
              <input matInput formControlName="identifier" autocomplete="username" />
              @if (form.controls.identifier.hasError('required')) {
                <mat-error>Ingresa tu usuario o correo</mat-error>
              }
            </mat-form-field>
            <button mat-flat-button class="boton" type="submit" [disabled]="cargando()">Enviar enlace</button>
          </form>
          <a class="volver" routerLink="/login">Volver al inicio de sesión</a>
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
    .volver { display: block; text-align: center; margin-top: 20px; font-size: 0.9rem; }
    .dev { background: #fff8e1; border-radius: 8px; padding: 10px 14px; margin-bottom: 16px; font-size: 0.85rem; word-break: break-all; }
  `,
})
export class ForgotPassword {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);

  readonly cargando = signal(false);
  readonly error = signal('');
  readonly mensaje = signal('');
  readonly devLink = signal('');

  readonly form = this.fb.nonNullable.group({
    identifier: ['', [Validators.required]],
  });

  enviar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.cargando.set(true);
    this.error.set('');
    this.mensaje.set('');
    this.devLink.set('');

    this.auth.olvideContrasena(this.form.getRawValue().identifier.trim()).subscribe({
      next: (resp) => {
        this.mensaje.set(resp.mensaje);
        this.devLink.set(resp.devLink ?? '');
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      },
    });
  }
}
