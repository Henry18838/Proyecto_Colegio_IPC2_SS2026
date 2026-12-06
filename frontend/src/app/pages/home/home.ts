import { Component, computed, inject } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { MENU } from '../../core/menu';
import { ROL_LABEL } from '../../core/models';

@Component({
  selector: 'app-home',
  imports: [RouterLink, MatCardModule, MatIconModule],
  template: `
    <div class="pagina">
      <h1>Hola, {{ auth.usuario()?.nombre }}</h1>
      <p class="subtitulo">Rol: {{ rolLabel() }}</p>

      <div class="accesos">
        @for (item of accesos(); track item.route) {
          <a [routerLink]="item.route" class="acceso">
            <mat-card appearance="outlined">
              <mat-card-content>
                <mat-icon>{{ item.icon }}</mat-icon>
                <span>{{ item.label }}</span>
              </mat-card-content>
            </mat-card>
          </a>
        }
      </div>
    </div>
  `,
  styles: `
    .accesos { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 16px; }
    .acceso { text-decoration: none; color: inherit; }
    mat-card-content { display: flex; align-items: center; gap: 12px; padding: 20px; }
    mat-icon { color: #1a56db; }
  `,
})
export class Home {
  readonly auth = inject(AuthService);

  readonly rolLabel = computed(() => {
    const rol = this.auth.rol();
    return rol ? ROL_LABEL[rol] : '';
  });

  readonly accesos = computed(() => {
    const rol = this.auth.rol();
    return MENU.filter((i) => i.route !== '/inicio' && (!i.roles || (rol && i.roles.includes(rol))));
  });
}
