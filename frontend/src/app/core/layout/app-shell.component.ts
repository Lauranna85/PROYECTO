import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { AuthService } from '../auth/auth.service';
import { AuthStateService } from '../auth/auth-state.service';
import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { NavigationItem } from './navigation.model';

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
  protected readonly authStatusLabel = computed(() => (this.isAuthenticated() ? 'Authenticated session' : 'Guest session'));
  protected readonly memberLabel = computed(() => {
    const member = this.currentMember();

    if (!member) {
      return 'Login required for protected modules';
    }

    return `${member.firstName} ${member.lastName}`.trim() || member.email;
  });

  protected readonly navigationItems: NavigationItem[] = [
    {
      label: 'Dashboard',
      route: '/',
      description: 'Overview placeholder'
    },
    {
      label: 'Profile',
      route: '/member/profile',
      description: 'Member profile placeholder'
    },
    {
      label: 'Reservations',
      route: '/reservations',
      description: 'Target booking placeholder'
    },
    {
      label: 'Classes',
      route: '/classes',
      description: 'Training sessions placeholder'
    },
    {
      label: 'Championships',
      route: '/championships',
      description: 'Competition area placeholder'
    }
  ];

  protected async logout(): Promise<void> {
    await this.authService.logout();
  }
}
