import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface ScopeCard {
  title: string;
  description: string;
  route: string;
}

@Component({
  selector: 'app-home-page',
  imports: [RouterLink, SectionCardComponent],
  templateUrl: './home-page.component.html',
  styleUrl: './home-page.component.scss'
})
export class HomePageComponent {
  protected readonly scopeCards: ScopeCard[] = [
    {
      title: 'Authentication',
      description: 'Placeholder entry point for login, token handling, and approval-aware access.',
      route: '/login'
    },
    {
      title: 'Member profile',
      description: 'Prepared for self-service profile viewing and editing aligned with `/members/me`.',
      route: '/member/profile'
    },
    {
      title: 'Reservations',
      description: 'Prepared for availability, booking requests, and approval workflows.',
      route: '/reservations'
    },
    {
      title: 'Classes',
      description: 'Prepared for class listing, enrollment, and monitor review flows.',
      route: '/classes'
    },
    {
      title: 'Championships',
      description: 'Prepared for championship listing, results, and participation notices.',
      route: '/championships'
    }
  ];
}
