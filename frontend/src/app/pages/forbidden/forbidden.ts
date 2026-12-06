import { Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-forbidden',
  imports: [RouterLink, MatButtonModule, MatIconModule],
  template: `
    <div class="pagina centro">
      <mat-icon class="grande">lock</mat-icon>
      <h1>Acceso denegado</h1>
      <p class="subtitulo">Tu rol no tiene permiso para ver esta sección.</p>
      <a mat-flat-button routerLink="/inicio">Volver al inicio</a>
    </div>
  `,
  styles: `
    .centro { text-align: center; padding-top: 80px; }
    .grande { font-size: 64px; width: 64px; height: 64px; color: #9ca3af; }
  `,
})
export class Forbidden {}
