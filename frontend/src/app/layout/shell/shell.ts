import { BreakpointObserver } from '@angular/cdk/layout';
import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { MENU } from '../../core/menu';
import { ROL_LABEL } from '../../core/models';

@Component({
  selector: 'app-shell',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatSidenavModule,
    MatListModule,
    MatIconModule,
    MatButtonModule,
  ],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  readonly auth = inject(AuthService);
  private readonly breakpoints = inject(BreakpointObserver);

  /** true en pantallas angostas: el menú se oculta y se abre con el botón de hamburguesa. */
  readonly movil = toSignal(this.breakpoints.observe('(max-width: 900px)').pipe(map((r) => r.matches)), {
    initialValue: false,
  });

  /** El menú solo muestra lo que el rol del usuario puede usar. */
  readonly menu = computed(() => {
    const rol = this.auth.rol();
    return MENU.filter((item) => !item.roles || (rol !== null && item.roles.includes(rol)));
  });

  readonly rolLabel = computed(() => {
    const rol = this.auth.rol();
    return rol ? ROL_LABEL[rol] : '';
  });
}
