import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { filterAdminOnlyItems } from '../../shared/utils/role-policies';
import { AuthService } from '../auth/auth.service';
import { AuthStateService } from '../auth/auth-state.service';
import { primaryNavigationItems } from './app-route-metadata';

@Component({
  selector: 'app-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app-shell.component.html',
  styleUrl: './app-shell.component.scss'
})
export class AppShellComponent {
  private readonly authState = inject(AuthStateService);
  private readonly authService = inject(AuthService);

  protected readonly isAuthenticated = this.authState.isAuthenticated;
  protected readonly currentMember = this.authState.member;
  protected readonly currentYear = new Date().getFullYear();
  protected readonly memberLabel = computed(() => {
    const member = this.currentMember();

    if (!member) {
      return 'Acceso de socios';
    }

    return `${member.firstName} ${member.lastName}`.trim() || member.email;
  });

  protected readonly navigationItems = computed(() => {
    if (!this.isAuthenticated()) {
      return [];
    }

    return filterAdminOnlyItems(primaryNavigationItems, this.currentMember()?.roles);
  });

  protected async logout(): Promise<void> {
    await this.authService.logout();
  }
}
