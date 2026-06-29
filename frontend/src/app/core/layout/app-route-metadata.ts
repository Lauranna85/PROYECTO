import { Route, Routes } from '@angular/router';

import { adminGuard, authGuard, guestOnlyGuard, monitorOrAdminGuard } from '../auth/auth.guard';
import { DashboardCard, NavigationItem } from './navigation.model';

type ComponentLoader = NonNullable<Route['loadComponent']>;

interface RouteMetadata {
  path: string;
  loadComponent: ComponentLoader;
  canActivate?: Route['canActivate'];
  children?: Routes;
  navigation?: Omit<NavigationItem, 'route'>;
  dashboardCard?: Omit<DashboardCard, 'route'>;
}

const shellRouteDefinitions: RouteMetadata[] = [
  {
    path: '',
    navigation: {
      label: 'Inicio',
      description: 'Portada principal del club y actividad destacada.',
      iconKey: 'home',
      exact: true
    },
    loadComponent: () => import('../../features/dashboard/pages/home-page.component').then((m) => m.HomePageComponent)
  },
  {
    path: 'cursos-iniciacion',
    loadComponent: () =>
      import('../../features/public/pages/initiation-courses-page.component').then((m) => m.InitiationCoursesPageComponent)
  },
  {
    path: 'member/profile',
    canActivate: [authGuard],
    navigation: {
      label: 'Perfil',
      description: 'Tu ficha personal, licencia y datos de miembro.',
      iconKey: 'profile'
    },
    dashboardCard: {
      eyebrow: 'Área de miembros',
      title: 'Perfil del miembro',
      description: 'Actualiza tus datos personales y consultá tu información deportiva.',
      actionLabel: 'Ver perfil'
    },
    loadComponent: () => import('../../features/member/pages/profile-page.component').then((m) => m.ProfilePageComponent)
  },
  {
    path: 'reservations',
    canActivate: [authGuard],
    navigation: {
      label: 'Reservas',
      description: 'Turnos de tiro, disponibilidad y seguimiento de reservas.',
      iconKey: 'reservations'
    },
    dashboardCard: {
      eyebrow: 'Flujo operativo',
      title: 'Reservas',
      description: 'Elegí tu turno, revisá la disponibilidad y seguí cada solicitud.',
      actionLabel: 'Ver reservas'
    },
    loadComponent: () => import('../../features/reservations/pages/reservations-page.component').then((m) => m.ReservationsPageComponent)
  },
  {
    path: 'classes',
    canActivate: [authGuard],
    navigation: {
      label: 'Clases',
      description: 'Sesiones del club, inscripciones y seguimiento formativo.',
      iconKey: 'classes'
    },
    dashboardCard: {
      eyebrow: 'Flujo operativo',
      title: 'Clases',
      description: 'Entrenamientos, publicaciones e inscripciones en un mismo espacio.',
      actionLabel: 'Ver clases'
    },
    loadComponent: () => import('../../features/classes/pages/classes-area-page.component').then((m) => m.ClassesAreaPageComponent),
    children: [
      {
        path: '',
        loadComponent: () => import('../../features/classes/pages/classes-page.component').then((m) => m.ClassesPageComponent)
      },
      {
        path: 'create',
        canActivate: [monitorOrAdminGuard],
        loadComponent: () => import('../../features/classes/pages/create-class-page.component').then((m) => m.CreateClassPageComponent)
      }
    ]
  },
  {
    path: 'championships',
    canActivate: [authGuard],
    navigation: {
      label: 'Campeonatos',
      description: 'Calendario competitivo, resultados y avisos del club.',
      iconKey: 'championships'
    },
    dashboardCard: {
      eyebrow: 'Flujo operativo',
      title: 'Campeonatos',
      description: 'Seguimiento de competiciones, resultados publicados y participación.',
      actionLabel: 'Ver campeonatos'
    },
    loadComponent: () => import('../../features/championships/pages/championships-page.component').then((m) => m.ChampionshipsPageComponent)
  },
  {
    path: 'admin',
    canActivate: [adminGuard],
    navigation: {
      label: 'Administración',
      description: 'Aprobaciones y gestión interna para el equipo del club.',
      iconKey: 'admin',
      requiresAdmin: true
    },
    dashboardCard: {
      eyebrow: 'Área administrativa',
      title: 'Operaciones administrativas',
      description: 'Centro de revisión para membresías y gestión de campeonatos.',
      actionLabel: 'Ver administración',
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
      description: 'Ingresá con tu cuenta para continuar con tu actividad en el club.',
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
      description: 'Completá tu solicitud de alta para incorporarte al club.',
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
    loadComponent: definition.loadComponent,
    children: definition.children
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
