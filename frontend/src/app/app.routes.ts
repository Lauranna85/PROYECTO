import { Routes } from '@angular/router';

import { authGuard, guestOnlyGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./core/layout/app-shell.component').then((m) => m.AppShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () => import('./features/dashboard/pages/home-page.component').then((m) => m.HomePageComponent)
      },
      {
        path: 'member/profile',
        canActivate: [authGuard],
        loadComponent: () => import('./features/member/pages/profile-page.component').then((m) => m.ProfilePageComponent)
      },
      {
        path: 'reservations',
        canActivate: [authGuard],
        loadComponent: () => import('./features/reservations/pages/reservations-page.component').then((m) => m.ReservationsPageComponent)
      },
      {
        path: 'classes',
        canActivate: [authGuard],
        loadComponent: () => import('./features/classes/pages/classes-page.component').then((m) => m.ClassesPageComponent)
      },
      {
        path: 'championships',
        canActivate: [authGuard],
        loadComponent: () => import('./features/championships/pages/championships-page.component').then((m) => m.ChampionshipsPageComponent)
      }
    ]
  },
  {
    path: 'login',
    canActivate: [guestOnlyGuard],
    loadComponent: () => import('./features/auth/pages/login-page.component').then((m) => m.LoginPageComponent)
  },
  {
    path: '**',
    redirectTo: ''
  }
];
