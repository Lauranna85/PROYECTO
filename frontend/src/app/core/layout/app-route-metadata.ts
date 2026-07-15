import { Route, Routes } from '@angular/router';

import { adminGuard, authGuard, guestOnlyGuard, monitorOrAdminGuard } from '../auth/auth.guard';
import { DashboardCard, NavigationItem } from './navigation.model';

type ComponentLoader = NonNullable<Route['loadComponent']>;

interface RouteMetadata {
  path: string;
  loadComponent: ComponentLoader;
  canActivate?: Route['canActivate'];
  children?: Routes;
  navigation?: Omit<NavigationItem, 'route' | 'requiresAuthentication'>;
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
    navigation: {
      label: 'Próximos cursos',
      description: 'Oferta pública de iniciación y próximas aperturas de cursos.',
      iconKey: 'courses'
    },
    loadComponent: () =>
      import('../../features/public/pages/initiation-courses-page.component').then((m) => m.InitiationCoursesPageComponent)
  },
  {
    path: 'clasificaciones-fata',
    navigation: {
      label: 'Clasificaciones FATA',
      description: 'Clasificaciones FATA visibles desde la web pública del club.',
      iconKey: 'championships'
    },
    dashboardCard: {
      eyebrow: 'Consulta pública',
      title: 'Clasificaciones FATA',
      description: 'Acceso directo a las clasificaciones FATA publicadas por temporada.',
      actionLabel: 'Ver clasificaciones FATA'
    },
    loadComponent: () => import('../../features/public/pages/fata-rankings-page.component').then((m) => m.FataRankingsPageComponent)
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
      description: 'Herramienta operativa de turnos, disponibilidad y seguimiento de reservas.',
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
      label: 'Entrenamiento',
      description: 'Herramienta operativa de sesiones, inscripciones y seguimiento formativo.',
      iconKey: 'classes',
      children: [
        {
          label: 'Ver clases',
          route: '/classes',
          description: 'Agenda diaria, seguimiento de alumnado confirmado y revisión operativa.',
          exact: true
        },
        {
          label: 'Crear clase',
          route: '/classes/create',
          description: 'Publicación dedicada de nuevas sesiones dentro del flujo operativo.',
          requiresPrivileged: true
        }
      ]
    },
    dashboardCard: {
      eyebrow: 'Flujo operativo',
      title: 'Clases',
      description: 'Entrenamientos, publicaciones e inscripciones en un mismo espacio.',
      actionLabel: 'Ver clases'
    },
    loadComponent: () => import('../../features/classes/pages/classes-page.component').then((m) => m.ClassesPageComponent)
  },
  {
    path: 'classes/create',
    canActivate: [monitorOrAdminGuard],
    loadComponent: () => import('../../features/classes/pages/create-class-page.component').then((m) => m.CreateClassPageComponent)
  },
  {
    path: 'palmares',
    canActivate: [authGuard],
    navigation: {
      label: 'Palmarés',
      description: 'Circuito deportivo, resultados y avisos vinculados al palmarés del club.',
      iconKey: 'championships'
    },
    dashboardCard: {
      eyebrow: 'Flujo operativo',
      title: 'Palmarés',
      description: 'Seguimiento del palmarés deportivo, resultados publicados y participación.',
      actionLabel: 'Ver palmarés'
    },
    loadComponent: () => import('../../features/palmares/pages/palmares-page.component').then((m) => m.MemberPalmaresPageComponent)
  },
  {
    path: 'admin',
    canActivate: [adminGuard],
    navigation: {
      label: 'Administración',
      description: 'Espacio administrativo de membresías, reservas de diana y seguimiento interno del club.',
      iconKey: 'admin',
      requiresAdmin: true
    },
    dashboardCard: {
      eyebrow: 'Área administrativa',
      title: 'Operaciones administrativas',
      description: 'Panel administrativo para membresías, reservas de diana y gestión interna.',
      actionLabel: 'Ver administración',
      requiresAdmin: true
    },
    loadComponent: () => import('../../features/admin/pages/admin-dashboard-page.component').then((m) => m.AdminDashboardPageComponent)
  },
  {
    path: 'admin/members',
    canActivate: [adminGuard],
    loadComponent: () => import('../../features/admin/pages/admin-members-page.component').then((m) => m.AdminMembersPageComponent)
  },
  {
    path: 'admin/reservations',
    canActivate: [adminGuard],
    loadComponent: () => import('../../features/admin/pages/admin-reservations-page.component').then((m) => m.AdminReservationsPageComponent)
  },
  {
    path: 'admin/trainings',
    canActivate: [adminGuard],
    loadComponent: () => import('../../features/admin/pages/admin-training-page.component').then((m) => m.AdminTrainingPageComponent)
  },
  {
    path: 'admin/member-requests',
    canActivate: [adminGuard],
    loadComponent: () => import('../../features/admin/pages/member-approvals-page.component').then((m) => m.MemberApprovalsPageComponent)
  },
  {
    path: 'admin/fata',
    canActivate: [adminGuard],
    loadComponent: () => import('../../features/admin/pages/admin-fata-page.component').then((m) => m.AdminFataPageComponent)
  },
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
          requiresAuthentication: Boolean(definition.canActivate?.length),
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
