import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { AuthService } from '../auth/auth.service';
import { AuthStateService } from '../auth/auth-state.service';
import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { primaryNavigationItems } from './app-route-metadata';
import { filterAdminOnlyItems } from '../../shared/utils/role-policies';

@Component({
  selector: 'app-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app-shell.component.html',
  styleUrl: './app-shell.component.scss'
})
export class AppShellComponent {
  private readonly environment = inject(APP_ENVIRONMENT);
  private readonly authState = inject(AuthStateService);
  private readonly authService = inject(AuthService);

  protected readonly backendBaseUrl = this.environment.apiBaseUrl;
  protected readonly isAuthenticated = this.authState.isAuthenticated;
  protected readonly currentMember = this.authState.member;
  protected readonly authStatusLabel = computed(() => (this.isAuthenticated() ? 'Sesión autenticada' : 'Sesión de invitado'));
  protected readonly memberLabel = computed(() => {
    const member = this.currentMember();

    if (!member) {
      return 'Inicia sesión para acceder a los módulos protegidos';
    }

    return `${member.firstName} ${member.lastName}`.trim() || member.email;
  });

  protected readonly navigationItems = computed(() => filterAdminOnlyItems(primaryNavigationItems, this.currentMember()?.roles));

  protected async logout(): Promise<void> {
    await this.authService.logout();
  }
}
