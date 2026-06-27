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
      label: 'Dashboard',
      description: 'Overview and quick access to active frontend flows.',
      exact: true
    },
    loadComponent: () => import('../../features/dashboard/pages/home-page.component').then((m) => m.HomePageComponent)
  },
  {
    path: 'member/profile',
    canActivate: [authGuard],
    navigation: {
      label: 'Profile',
      description: 'View and update the authenticated member profile.'
    },
    dashboardCard: {
      eyebrow: 'Member area',
      title: 'Member profile',
      description: 'Real self-service profile viewing and editing aligned with `GET/PUT /members/me`.',
      actionLabel: 'Open profile'
    },
    loadComponent: () => import('../../features/member/pages/profile-page.component').then((m) => m.ProfilePageComponent)
  },
  {
    path: 'reservations',
    canActivate: [authGuard],
    navigation: {
      label: 'Reservations',
      description: 'Browse availability, book, review, and cancel reservations.'
    },
    dashboardCard: {
      eyebrow: 'Operational flow',
      title: 'Reservations',
      description: 'Real availability, reservation requests, approval review, and cancellation flows.',
      actionLabel: 'Open reservations'
    },
    loadComponent: () => import('../../features/reservations/pages/reservations-page.component').then((m) => m.ReservationsPageComponent)
  },
  {
    path: 'classes',
    canActivate: [authGuard],
    navigation: {
      label: 'Classes',
      description: 'Review sessions, enrollments, publishing, and staff actions.'
    },
    dashboardCard: {
      eyebrow: 'Operational flow',
      title: 'Classes',
      description: 'Real class listing, enrollment, publishing, and monitor/admin review flows.',
      actionLabel: 'Open classes'
    },
    loadComponent: () => import('../../features/classes/pages/classes-page.component').then((m) => m.ClassesPageComponent)
  },
  {
    path: 'championships',
    canActivate: [authGuard],
    navigation: {
      label: 'Championships',
      description: 'Explore competitions, published results, and participation notices.'
    },
    dashboardCard: {
      eyebrow: 'Operational flow',
      title: 'Championships',
      description: 'Real championship listing, published results, and participation notices for members.',
      actionLabel: 'Open championships'
    },
    loadComponent: () => import('../../features/championships/pages/championships-page.component').then((m) => m.ChampionshipsPageComponent)
  },
  {
    path: 'admin',
    canActivate: [adminGuard],
    navigation: {
      label: 'Admin',
      description: 'Operational entry point for approvals and admin-only workflows.',
      requiresAdmin: true
    },
    dashboardCard: {
      eyebrow: 'Admin area',
      title: 'Admin operations',
      description: 'Central admin entry point for member approvals, reviewer queues, and championship management.',
      actionLabel: 'Open admin area',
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
      eyebrow: 'Authentication',
      title: 'Login',
      description: 'Real backend authentication with token bootstrap and protected-route access control.',
      actionLabel: 'Open login'
    },
    loadComponent: () => import('../../features/auth/pages/login-page.component').then((m) => m.LoginPageComponent)
  },
  {
    path: 'register',
    canActivate: [guestOnlyGuard],
    dashboardCard: {
      eyebrow: 'Authentication',
      title: 'Register',
      description: 'Public member registration aligned with backend validation and pending-approval onboarding.',
      actionLabel: 'Open registration'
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
