import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { AuthService } from '../auth/auth.service';
import { AuthStateService } from '../auth/auth-state.service';
import { AppShellComponent } from './app-shell.component';

@Component({ template: '', standalone: true })
class DummyRouteComponent {}

describe('AppShellComponent', () => {
  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  function appRoutes() {
    return [
      { path: '', component: DummyRouteComponent },
      { path: 'palmares', component: DummyRouteComponent },
      { path: 'admin', component: DummyRouteComponent },
      { path: 'admin/fata', component: DummyRouteComponent },
      { path: 'admin/reservations', component: DummyRouteComponent },
      { path: 'member/profile', component: DummyRouteComponent },
      { path: 'classes', component: DummyRouteComponent }
    ];
  }

  it('shows only public navigation for guests', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => false,
            member: () => null
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;

    expect(text).toContain('Acceso de socios');
    expect(text).toContain('Inicio');
    expect(text).toContain('Próximos cursos');
    expect(text).not.toContain('Palmarés');
    expect(text).not.toContain('Perfil');
    expect(text).not.toContain('Reservas');
    expect(text).not.toContain('Entrenamiento');
    expect(text).not.toContain('Clasificaciones FATA');
    expect(text).not.toContain('Administración');
    expect(fixture.nativeElement.querySelector('nav')).not.toBeNull();
  });

  it('shows member navigation after login', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 12,
              firstName: 'Lucía',
              lastName: 'Pérez',
              email: 'lucia@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'STUDENT',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_STUDENT']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;
    const navText = fixture.nativeElement.querySelector('nav')?.textContent ?? '';
    const settingsTrigger = fixture.nativeElement.querySelector('.settings-trigger');
    const settingsMemberLabel = fixture.nativeElement.querySelector('.settings-menu__member-label');

    expect(text).toContain('Perfil');
    expect(text).toContain('Reservas');
    expect(text).toContain('Próximos cursos');
    expect(text).not.toContain('Clasificaciones FATA');
    expect(text).toContain('Entrenamiento');
    expect(navText).not.toContain('Perfil');
    expect(text).not.toContain('Ver clases');
    expect(text).not.toContain('Crear clase');
    expect(text).toContain('Palmarés');
    expect(text).not.toContain('Administración');
    expect(text).toContain('Cerrar sesión');
    expect(settingsTrigger).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.member-pill')).toBeNull();
    expect(settingsMemberLabel?.textContent).toContain('Lucía Pérez');
    expect(fixture.nativeElement.querySelector('nav')).not.toBeNull();
  });

  it('shows privileged training submenu entries for monitor roles', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 16,
              firstName: 'Mara',
              lastName: 'Gómez',
              email: 'mara@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'MEMBER',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_MONITOR']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Ver clases');
    expect(fixture.nativeElement.textContent).toContain('Crear clase');
    expect(fixture.nativeElement.querySelectorAll('.nav-link--toggle').length).toBe(2);
    expect(fixture.nativeElement.querySelector('.settings-trigger')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.member-pill')).toBeNull();
  });

  it('keeps admins in the dedicated admin shell outside the admin area too', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 21,
              firstName: 'Ana',
              lastName: 'Ruiz',
              email: 'ana@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'MEMBER',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_ADMIN']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const navText = fixture.nativeElement.querySelector('nav')?.textContent ?? '';

    expect(fixture.nativeElement.querySelector('.admin-shell')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.admin-banner')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.admin-body')).not.toBeNull();
    expect(navText).toContain('Panel');
    expect(navText).toContain('Palmarés');
    expect(navText).toContain('Miembros');
    expect(navText).toContain('Reservas de diana');
    expect(navText).toContain('Entrenamientos');
    expect(fixture.nativeElement.querySelector('.admin-shell-menubar')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Sincronizar');
    expect(fixture.nativeElement.textContent).not.toContain('Sincronizar FATA');
    expect(fixture.nativeElement.textContent).toContain('Perfil');
    expect(fixture.nativeElement.textContent).toContain('Cerrar sesión');
    expect(navText).not.toContain('Próximos cursos');
    expect(fixture.nativeElement.textContent).toContain('Reservas de diana');
    expect(fixture.nativeElement.querySelector('.settings-trigger')).toBeNull();
    expect(fixture.nativeElement.querySelectorAll('.admin-nav-list .admin-nav-link__description').length).toBe(0);
  });

  it('renders the dedicated admin shell when routed under /admin', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 21,
              firstName: 'Ana',
              lastName: 'Ruiz',
              email: 'ana@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'MEMBER',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_ADMIN']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    const router = TestBed.inject(Router);

    await router.navigateByUrl('/admin');
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const navText = fixture.nativeElement.querySelector('nav')?.textContent ?? '';
    expect(fixture.nativeElement.querySelector('.admin-shell')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.admin-banner')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.admin-body')).not.toBeNull();
    expect(navText).toContain('Panel');
    expect(navText).toContain('Miembros');
    expect(navText).toContain('Reservas de diana');
    expect(navText).toContain('Entrenamientos');
    expect(navText).toContain('Altas pendientes');
    expect(navText).not.toContain('Palmarés');
    expect(fixture.nativeElement.textContent).toContain('Modo administración');
    expect(fixture.nativeElement.querySelector('.admin-topbar')).toBeNull();
    expect(fixture.nativeElement.textContent).not.toContain('Accesos operativos complementarios');
    expect(fixture.nativeElement.querySelector('.admin-shell-menubar')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Sincronizar');
    expect(fixture.nativeElement.textContent).not.toContain('Sincronizar FATA');
    expect(fixture.nativeElement.textContent).toContain('Perfil');
    expect(fixture.nativeElement.textContent).toContain('Cerrar sesión');
    expect(fixture.nativeElement.querySelector('.settings-trigger')).toBeNull();
    expect(fixture.nativeElement.querySelectorAll('.admin-nav-list .admin-nav-link__description').length).toBe(0);
  });

  it('keeps profile and logout access on non-home admin routes', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 21,
              firstName: 'Ana',
              lastName: 'Ruiz',
              email: 'ana@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'MEMBER',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_ADMIN']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    const router = TestBed.inject(Router);

    await router.navigateByUrl('/admin/reservations');
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.admin-banner')).not.toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Perfil');
    expect(fixture.nativeElement.textContent).toContain('Cerrar sesión');
    expect(fixture.nativeElement.querySelector('.admin-shell-menubar')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Sincronizar');
    expect(fixture.nativeElement.textContent).not.toContain('Sincronizar FATA');
    expect(fixture.nativeElement.textContent).not.toContain('Accesos operativos complementarios');
    expect(fixture.nativeElement.querySelector('.admin-topbar')).toBeNull();
  });

  it('keeps sync before the final profile and logout sidebar actions', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 21,
              firstName: 'Ana',
              lastName: 'Ruiz',
              email: 'ana@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'MEMBER',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_ADMIN']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const actionLabels = Array.from<HTMLElement>(fixture.nativeElement.querySelectorAll('.admin-sidebar-actions > *')).map(
      (element) => (element.textContent ?? '').trim()
    );

    expect(actionLabels).toEqual(['Sincronizar', 'Perfil', 'Cerrar sesión']);
  });

  it('keeps the admin shell focused on content on the profile route', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 21,
              firstName: 'Ana',
              lastName: 'Ruiz',
              email: 'ana@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'MEMBER',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_ADMIN']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    const router = TestBed.inject(Router);

    await router.navigateByUrl('/member/profile');
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.admin-topbar')).toBeNull();
    expect(fixture.nativeElement.querySelector('.admin-banner')).not.toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Cerrar sesión');
    expect(fixture.nativeElement.querySelector('.admin-shell-menubar')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Sincronizar');
    expect(fixture.nativeElement.textContent).not.toContain('Sincronizar FATA');
  });

  it('links the admin sync shortcut to the dedicated FATA route', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 21,
              firstName: 'Ana',
              lastName: 'Ruiz',
              email: 'ana@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'MEMBER',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_ADMIN']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const syncLink = fixture.nativeElement.querySelector('.admin-nav-link--sync-shortcut') as HTMLAnchorElement | null;

    expect(syncLink?.textContent).toContain('Sincronizar');
    expect(syncLink?.getAttribute('href')).toContain('/admin/fata');
    expect(syncLink?.classList.contains('active')).toBe(false);
  });

  it('navigates to the dedicated admin fata route from the shortcut', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 21,
              firstName: 'Ana',
              lastName: 'Ruiz',
              email: 'ana@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'MEMBER',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_ADMIN']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    const router = TestBed.inject(Router);

    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const syncLink = fixture.nativeElement.querySelector('.admin-nav-link--sync-shortcut') as HTMLAnchorElement;

    syncLink.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(router.url).toBe('/admin/fata');
  });

  it('opens and closes the settings menu on hover without requiring a click', async () => {
    vi.useFakeTimers();

    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 12,
              firstName: 'Lucía',
              lastName: 'Pérez',
              email: 'lucia@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'STUDENT',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_STUDENT']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    const component = fixture.componentInstance as unknown as {
      isSettingsMenuOpen: () => boolean;
      handleMenuHover: (route: string) => void;
      scheduleSubmenuClose: () => void;
      closeSubmenu: () => void;
    };

    fixture.detectChanges();

    expect(component.isSettingsMenuOpen()).toBe(false);

    component.handleMenuHover('settings-menu');
    fixture.detectChanges();

    expect(component.isSettingsMenuOpen()).toBe(true);
    expect(fixture.nativeElement.querySelector('.settings-entry').classList.contains('nav-entry--open')).toBe(true);
    expect(fixture.nativeElement.querySelector('.settings-menu__member-label')?.textContent).toContain('Lucía Pérez');

    component.scheduleSubmenuClose();
    component.handleMenuHover('settings-menu');
    vi.advanceTimersByTime(200);
    fixture.detectChanges();

    expect(component.isSettingsMenuOpen()).toBe(true);

    component.closeSubmenu();
    fixture.detectChanges();

    expect(component.isSettingsMenuOpen()).toBe(false);
  });

  it('opens a privileged navigation submenu on hover and closes it on mouse leave', async () => {
    vi.useFakeTimers();

    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter(appRoutes()),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 16,
              firstName: 'Mara',
              lastName: 'Gómez',
              email: 'mara@example.com',
              phone: null,
              birthDate: null,
              dni: '12345678',
              licenseNumber: null,
              licenseExpiryDate: null,
              accountStatus: 'ACTIVE',
              memberType: 'MEMBER',
              bowType: null,
              bowCategory: null,
              competitionCategory: null,
              roles: ['ROLE_MONITOR']
            })
          }
        },
        {
          provide: AuthService,
          useValue: {
            logout: async () => undefined
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AppShellComponent);
    const component = fixture.componentInstance as unknown as {
      isSubmenuOpen: (route: string) => boolean;
      handleMenuHover: (route: string) => void;
      scheduleSubmenuClose: () => void;
    };

    fixture.detectChanges();

    expect(component.isSubmenuOpen('/classes')).toBe(false);

    component.handleMenuHover('/classes');
    fixture.detectChanges();

    expect(component.isSubmenuOpen('/classes')).toBe(true);

    component.scheduleSubmenuClose();
    fixture.detectChanges();

    expect(component.isSubmenuOpen('/classes')).toBe(true);

    vi.advanceTimersByTime(121);
    fixture.detectChanges();

    expect(component.isSubmenuOpen('/classes')).toBe(false);
  });
});
