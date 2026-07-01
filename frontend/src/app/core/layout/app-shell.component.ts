import { NgTemplateOutlet } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { isAdminRole, isMonitorOrAdminRole } from '../../shared/utils/role-policies';
import { AuthService } from '../auth/auth.service';
import { AuthStateService } from '../auth/auth-state.service';
import { primaryNavigationItems } from './app-route-metadata';
import { NavigationItem } from './navigation.model';

const REDUNDANT_SUBMENU_CHILD_COUNT = 1;
const SETTINGS_MENU_KEY = 'settings-menu';

const adminNavigationItems: readonly NavigationItem[] = [
  {
    label: 'Panel',
    route: '/admin',
    description: 'Resumen general del workspace administrativo.',
    iconKey: 'admin',
    exact: true,
    requiresAuthentication: true,
    requiresAdmin: true
  },
  {
    label: 'Miembros',
    route: '/admin/members',
    description: 'Directorio global de miembros del club.',
    iconKey: 'admin',
    requiresAuthentication: true,
    requiresAdmin: true
  },
  {
    label: 'Reservas por fecha',
    route: '/admin/reservations',
    description: 'Consulta administrativa de reservas por fecha y estado.',
    iconKey: 'admin',
    requiresAuthentication: true,
    requiresAdmin: true
  },
  {
    label: 'Altas pendientes',
    route: '/admin/member-requests',
    description: 'Cola administrativa de solicitudes de alta.',
    iconKey: 'admin',
    requiresAuthentication: true,
    requiresAdmin: true
  }
];

const adminOperationalLinks = [
  {
    label: 'Reservas operativas',
    route: '/reservations'
  }
] as const;

const adminAccountLinks = [
  {
    label: 'Perfil',
    route: '/member/profile',
    description: 'Acceso a tus datos, credenciales y configuración personal.'
  }
] as const;

interface AdminTopbarAction {
  label: string;
  title: string;
  description: string;
  route: string;
}

const adminTopbarActionsByRoute: Record<string, readonly AdminTopbarAction[]> = {
  '/admin': [
    {
      label: 'Prioridad inmediata',
      title: 'Revisar altas pendientes',
      description: 'Entrá a la cola de aprobaciones para destrabar ingresos nuevos.',
      route: '/admin/member-requests'
    },
    {
      label: 'Control global',
      title: 'Ver reservas administrativas',
      description: 'Entrá al tablero de reservas por fecha para revisar estados, personas y seguimiento administrativo.',
      route: '/admin/reservations'
    }
  ],
  '/admin/members': [
    {
      label: 'Siguiente paso',
      title: 'Abrir altas pendientes',
      description: 'Validá solicitudes nuevas antes de que aparezcan en el directorio estable.',
      route: '/admin/member-requests'
    },
    {
      label: 'Resumen',
      title: 'Volver al panel',
      description: 'Recuperá la vista consolidada del workspace administrativo.',
      route: '/admin'
    }
  ],
  '/admin/reservations': [
    {
      label: 'Cruce recomendado',
      title: 'Abrir altas pendientes',
      description: 'Contrastá el estado de reservas con nuevas aprobaciones para sostener el control administrativo.',
      route: '/admin/member-requests'
    },
    {
      label: 'Resumen',
      title: 'Volver al panel',
      description: 'Volvé al panorama consolidado para revisar membresías y pendientes.',
      route: '/admin'
    }
  ],
  '/admin/member-requests': [
    {
      label: 'Cruce recomendado',
      title: 'Abrir directorio de miembros',
      description: 'Contrastá información existente antes de aprobar o rechazar solicitudes.',
      route: '/admin/members'
    },
    {
      label: 'Resumen',
      title: 'Volver al panel',
      description: 'Retomá la visión general del workspace después de resolver pendientes.',
      route: '/admin'
    }
  ]
};

@Component({
  selector: 'app-shell',
  imports: [NgTemplateOutlet, RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app-shell.component.html',
  styleUrl: './app-shell.component.scss'
})
export class AppShellComponent {
  private readonly authState = inject(AuthStateService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly openMenuKey = signal<string | null>(null);
  private readonly currentUrl = signal(this.router.url);

  protected readonly isAuthenticated = this.authState.isAuthenticated;
  protected readonly currentMember = this.authState.member;
  protected readonly currentYear = new Date().getFullYear();
  protected readonly hasAdminRole = computed(() => isAdminRole(this.currentMember()?.roles));
  protected readonly isAdminLayout = computed(() => this.hasAdminRole());
  protected readonly settingsMenuItems = [
    {
      label: 'Perfil',
      route: '/member/profile'
    }
  ] as const;
  protected readonly memberLabel = computed(() => {
    const member = this.currentMember();

    if (!member) {
      return 'Acceso de socios';
    }

    return `${member.firstName} ${member.lastName}`.trim() || member.email;
  });
  protected readonly shellEyebrow = computed(() => (this.isAdminLayout() ? 'ADDON Sport · Administración' : 'ADDON Sport'));
  protected readonly shellTitle = computed(() =>
    this.isAdminLayout() ? 'Centro administrativo del club' : 'Club de Tiro con Arco'
  );
  protected readonly shellSummary = computed(() =>
    this.isAdminLayout()
      ? `Modo administración · membresías, reservas por fecha y control interno · Temporada ${this.currentYear}`
      : `Escuela, entrenamientos y gestión deportiva · Temporada ${this.currentYear}`
  );
  protected readonly navigationAriaLabel = computed(() =>
    this.isAdminLayout() ? 'Navegación administrativa principal' : 'Navegación principal'
  );
  protected readonly adminSection = computed(() => resolveAdminSection(this.currentUrl()));
  protected readonly adminTopbarActions = computed(
    () => adminTopbarActionsByRoute[this.adminSection().route] ?? adminTopbarActionsByRoute['/admin']
  );
  protected readonly adminOperationalLinks = adminOperationalLinks;
  protected readonly adminAccountLinks = adminAccountLinks;
  protected readonly navigationItems = computed(() =>
    this.isAdminLayout()
      ? adminNavigationItems.slice()
      : filterVisibleNavigationItems(
          primaryNavigationItems.filter((item) => item.route !== '/member/profile'),
          this.isAuthenticated(),
          this.currentMember()?.roles
        )
  );

  constructor() {
    this.router.events.subscribe((event) => {
      if (event instanceof NavigationEnd) {
        this.currentUrl.set(event.urlAfterRedirects);
        this.closeSubmenu();
      }
    });
  }

  protected isSubmenuOpen(route: string): boolean {
    return this.openMenuKey() === route;
  }

  protected openSubmenu(route: string): void {
    this.openMenuKey.set(route);
  }

  protected toggleSubmenu(route: string): void {
    this.openMenuKey.update((currentRoute) => (currentRoute === route ? null : route));
  }

  protected handleMenuHover(route: string): void {
    this.openSubmenu(route);
  }

  protected handleMenuFocusIn(route: string): void {
    this.openSubmenu(route);
  }

  protected handleMenuFocusOut(event: FocusEvent): void {
    const currentTarget = event.currentTarget;

    if (!(currentTarget instanceof HTMLElement)) {
      this.closeSubmenu();
      return;
    }

    const relatedTarget = event.relatedTarget;

    if (relatedTarget instanceof Node && currentTarget.contains(relatedTarget)) {
      return;
    }

    this.closeSubmenu();
  }

  protected isSettingsMenuOpen(): boolean {
    return this.isSubmenuOpen(SETTINGS_MENU_KEY);
  }

  protected toggleSettingsMenu(): void {
    this.toggleSubmenu(SETTINGS_MENU_KEY);
  }

  protected closeSubmenu(): void {
    this.openMenuKey.set(null);
  }

  protected async logout(): Promise<void> {
    await this.authService.logout();
  }
}

function resolveAdminSection(url: string): NavigationItem {
  return adminNavigationItems.find((item) => url === item.route || url.startsWith(`${item.route}/`)) ?? adminNavigationItems[0];
}

function filterVisibleNavigationItems(
  items: readonly NavigationItem[],
  isAuthenticated: boolean,
  roles: readonly string[] | null | undefined
): NavigationItem[] {
  const isAdmin = isAdminRole(roles);
  const isPrivileged = isMonitorOrAdminRole(roles);

  return items.flatMap((item) => {
    if (item.requiresAuthentication && !isAuthenticated) {
      return [];
    }

    if (item.requiresAdmin && !isAdmin) {
      return [];
    }

    if (item.requiresPrivileged && !isPrivileged) {
      return [];
    }

    const visibleChildren = item.children?.length
      ? filterVisibleNavigationItems(item.children, isAuthenticated, roles)
      : undefined;

    const children = shouldCollapseSubmenu(item, visibleChildren) ? undefined : visibleChildren;

    return [
      {
        ...item,
        children
      }
    ];
  });
}

function shouldCollapseSubmenu(item: NavigationItem, children: NavigationItem[] | undefined): boolean {
  return children?.length === REDUNDANT_SUBMENU_CHILD_COUNT && children[0]?.route === item.route;
}
