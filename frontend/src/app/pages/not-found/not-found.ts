import { Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink, MatButtonModule, MatIconModule],
  template: `
    <div class="pagina centro">
      <mat-icon class="grande">search_off</mat-icon>
      <h1>Página no encontrada</h1>
      <p class="subtitulo">La dirección que buscas no existe.</p>
      <a mat-flat-button routerLink="/inicio">Ir al inicio</a>
    </div>
  `,
  styles: `
    .centro { text-align: center; padding-top: 80px; }
    .grande { font-size: 64px; width: 64px; height: 64px; color: #9ca3af; }
  `,
})
export class NotFound {}
