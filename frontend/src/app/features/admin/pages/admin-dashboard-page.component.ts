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
      title: 'Aprobaciones pendientes de miembros',
      description: 'Revisa nuevas solicitudes de membresía con los endpoints existentes de aprobación y rechazo.',
      route: '/admin/member-requests',
      actionLabel: 'Abrir aprobaciones'
    },
    {
      title: 'Reservas pendientes',
      description: 'Abre el flujo actual de revisión de reservas para aprobar o rechazar solicitudes de dianas pendientes.',
      route: '/reservations',
      actionLabel: 'Abrir revisión de reservas'
    },
    {
      title: 'Clases pendientes',
      description: 'Abre el flujo actual de revisión de clases para confirmar o rechazar inscripciones pendientes.',
      route: '/classes',
      actionLabel: 'Abrir revisión de clases'
    },
    {
      title: 'Administración de campeonatos',
      description: 'Usa un acceso administrativo dedicado para crear campeonatos manualmente y actualizar resultados.',
      route: '/admin/championships',
      actionLabel: 'Abrir administración de campeonatos'
    }
  ];
}
