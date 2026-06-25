import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { dashboardCards } from '../../../core/layout/app-route-metadata';
import { filterAdminOnlyItems } from '../../../shared/utils/role-policies';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

@Component({
  selector: 'app-home-page',
  imports: [RouterLink, SectionCardComponent],
  templateUrl: './home-page.component.html',
  styleUrl: './home-page.component.scss'
})
export class HomePageComponent {
  private readonly authState = inject(AuthStateService);

  protected readonly scopeCards = computed(() => filterAdminOnlyItems(dashboardCards, this.authState.member()?.roles));
}
