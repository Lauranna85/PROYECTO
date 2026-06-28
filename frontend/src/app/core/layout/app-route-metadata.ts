import { Route, Routes } from '@angular/router';

import { adminGuard, authGuard, guestOnlyGuard } from '../auth/auth.guard';
import { DashboardCard, NavigationItem } from './navigation.model';

type ComponentLoader = NonNullable<Route['loadComponent']>;

interface RouteMetadata {
  path: string;
  loadComponent: ComponentLoader;
  canActivate?: Route['canActivate'];
  navigation?: Omit<NavigationItem, 'route'>;
  dashboardCard?: Omit<DashboardCard, 'route'>;
}

const shellRouteDefinitions: RouteMetadata[] = [
  {
    path: '',
    navigation: {
      label: 'Inicio',
      description: 'Vista general y acceso rápido a los flujos activos del frontend.',
      exact: true
    },
    loadComponent: () => import('../../features/dashboard/pages/home-page.component').then((m) => m.HomePageComponent)
  },
  {
    path: 'member/profile',
    canActivate: [authGuard],
    navigation: {
      label: 'Perfil',
      description: 'Consulta y actualiza el perfil del miembro autenticado.'
    },
    dashboardCard: {
      eyebrow: 'Área de miembros',
      title: 'Perfil del miembro',
      description: 'Consulta y edición real del perfil personal alineada con `GET/PUT /members/me`.',
      actionLabel: 'Abrir perfil'
    },
    loadComponent: () => import('../../features/member/pages/profile-page.component').then((m) => m.ProfilePageComponent)
  },
  {
    path: 'reservations',
    canActivate: [authGuard],
    navigation: {
      label: 'Reservas',
      description: 'Consulta disponibilidad, reserva, revisa y cancela reservas.'
    },
    dashboardCard: {
      eyebrow: 'Flujo operativo',
      title: 'Reservas',
      description: 'Disponibilidad real, solicitudes de reserva, revisión y cancelación.',
      actionLabel: 'Abrir reservas'
    },
    loadComponent: () => import('../../features/reservations/pages/reservations-page.component').then((m) => m.ReservationsPageComponent)
  },
  {
    path: 'classes',
    canActivate: [authGuard],
    navigation: {
      label: 'Clases',
      description: 'Consulta sesiones, inscripciones, publicaciones y acciones del personal.'
    },
    dashboardCard: {
      eyebrow: 'Flujo operativo',
      title: 'Clases',
      description: 'Listado real de clases, inscripciones, publicación y revisión de monitoría/administración.',
      actionLabel: 'Abrir clases'
    },
    loadComponent: () => import('../../features/classes/pages/classes-page.component').then((m) => m.ClassesPageComponent)
  },
  {
    path: 'championships',
    canActivate: [authGuard],
    navigation: {
      label: 'Campeonatos',
      description: 'Explora competiciones, resultados publicados y avisos de participación.'
    },
    dashboardCard: {
      eyebrow: 'Flujo operativo',
      title: 'Campeonatos',
      description: 'Listado real de campeonatos, resultados publicados y avisos de participación para miembros.',
      actionLabel: 'Abrir campeonatos'
    },
    loadComponent: () => import('../../features/championships/pages/championships-page.component').then((m) => m.ChampionshipsPageComponent)
  },
  {
    path: 'admin',
    canActivate: [adminGuard],
    navigation: {
      label: 'Administración',
      description: 'Punto de entrada operativo para aprobaciones y flujos exclusivos de administración.',
      requiresAdmin: true
    },
    dashboardCard: {
      eyebrow: 'Área administrativa',
      title: 'Operaciones administrativas',
      description: 'Entrada central para aprobaciones de miembros, colas de revisión y gestión de campeonatos.',
      actionLabel: 'Abrir administración',
      requiresAdmin: true
    },
    loadComponent: () => import('../../features/admin/pages/admin-dashboard-page.component').then((m) => m.AdminDashboardPageComponent)
  },
  {
    path: 'admin/member-requests',
    canActivate: [adminGuard],
    loadComponent: () => import('../../features/admin/pages/member-approvals-page.component').then((m) => m.MemberApprovalsPageComponent)
  },
  {
    path: 'admin/championships',
    canActivate: [adminGuard],
    loadComponent: () => import('../../features/admin/pages/admin-championships-page.component').then((m) => m.AdminChampionshipsPageComponent)
  }
];

const standaloneRouteDefinitions: RouteMetadata[] = [
  {
    path: 'login',
    canActivate: [guestOnlyGuard],
    dashboardCard: {
      eyebrow: 'Autenticación',
      title: 'Acceso',
      description: 'Autenticación real contra el backend con carga de tokens y control de acceso a rutas protegidas.',
      actionLabel: 'Abrir acceso'
    },
    loadComponent: () => import('../../features/auth/pages/login-page.component').then((m) => m.LoginPageComponent)
  },
  {
    path: 'register',
    canActivate: [guestOnlyGuard],
    dashboardCard: {
      eyebrow: 'Autenticación',
      title: 'Registro',
      description: 'Registro público de miembros alineado con la validación del backend y el alta pendiente de aprobación.',
      actionLabel: 'Abrir registro'
    },
    loadComponent: () => import('../../features/auth/pages/register-page.component').then((m) => m.RegisterPageComponent)
  }
];

function toAbsoluteRoute(path: string): string {
  return path ? `/${path}` : '/';
}

function toRoute(definition: RouteMetadata): Route {
  return {
    path: definition.path,
    canActivate: definition.canActivate,
    loadComponent: definition.loadComponent
  };
}

export const primaryNavigationItems: NavigationItem[] = shellRouteDefinitions.flatMap((definition) =>
  definition.navigation
    ? [
        {
          ...definition.navigation,
          route: toAbsoluteRoute(definition.path)
        }
      ]
    : []
);

export const dashboardCards: DashboardCard[] = [...standaloneRouteDefinitions, ...shellRouteDefinitions].flatMap((definition) =>
  definition.dashboardCard
    ? [
        {
          ...definition.dashboardCard,
          route: toAbsoluteRoute(definition.path)
        }
      ]
    : []
);

export const shellChildRoutes: Routes = shellRouteDefinitions.map(toRoute);

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./app-shell.component').then((m) => m.AppShellComponent),
    children: shellChildRoutes
  },
  ...standaloneRouteDefinitions.map(toRoute),
  {
    path: '**',
    redirectTo: ''
  }
];
