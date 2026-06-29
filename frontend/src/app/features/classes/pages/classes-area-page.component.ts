import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { isMonitorOrAdminRole } from '../../../shared/utils/role-policies';

interface ClassesSubnavigationItem {
  label: string;
  route: string;
  description: string;
  exact?: boolean;
}

@Component({
  selector: 'app-classes-area-page',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './classes-area-page.component.html',
  styleUrl: './classes-area-page.component.scss'
})
export class ClassesAreaPageComponent {
  private readonly authState = inject(AuthStateService);

  protected readonly isPrivileged = computed(() => isMonitorOrAdminRole(this.authState.member()?.roles));
  protected readonly subnavigationItems: readonly ClassesSubnavigationItem[] = [
    {
      label: 'Ver clases',
      route: '/classes',
      description: 'Agenda diaria, seguimiento de alumnado confirmado y revisión operativa.',
      exact: true
    },
    {
      label: 'Crear clase',
      route: '/classes/create',
      description: 'Publicación dedicada de nuevas sesiones para monitoría y administración.'
    }
  ];
}
