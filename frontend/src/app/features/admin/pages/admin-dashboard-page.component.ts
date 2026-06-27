import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface AdminEntryCard {
  title: string;
  description: string;
  route: string;
  actionLabel: string;
}

@Component({
  selector: 'app-admin-dashboard-page',
  imports: [RouterLink, SectionCardComponent],
  templateUrl: './admin-dashboard-page.component.html',
  styleUrl: './admin-dashboard-page.component.scss'
})
export class AdminDashboardPageComponent {
  protected readonly cards: readonly AdminEntryCard[] = [
    {
      title: 'Pending member approvals',
      description: 'Review new membership requests with the existing admin approval and rejection endpoints.',
      route: '/admin/member-requests',
      actionLabel: 'Open approvals'
    },
    {
      title: 'Pending reservations',
      description: 'Open the existing reservations reviewer flow to approve or reject pending target requests.',
      route: '/reservations',
      actionLabel: 'Open reservations review'
    },
    {
      title: 'Pending classes',
      description: 'Open the existing class review flow to confirm or reject pending enrollments.',
      route: '/classes',
      actionLabel: 'Open class review'
    },
    {
      title: 'Championship admin',
      description: 'Use a dedicated admin entry point for manual championship creation and result updates.',
      route: '/admin/championships',
      actionLabel: 'Open championship admin'
    }
  ];
}
