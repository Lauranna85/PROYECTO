import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { AuthService } from '../auth/auth.service';
import { AuthStateService } from '../auth/auth-state.service';
import { AppShellComponent } from './app-shell.component';

describe('AppShellComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('shows only public navigation for guests', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter([]),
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
    expect(text).not.toContain('Perfil');
    expect(text).not.toContain('Reservas');
    expect(text).not.toContain('Entrenamiento');
    expect(text).not.toContain('Campeonatos');
    expect(text).not.toContain('Administración');
    expect(fixture.nativeElement.querySelector('nav')).not.toBeNull();
  });

  it('shows member navigation after login', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter([]),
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

    expect(text).toContain('Perfil');
    expect(text).toContain('Reservas');
    expect(text).toContain('Próximos cursos');
    expect(text).toContain('Entrenamiento');
    expect(navText).not.toContain('Perfil');
    expect(text).not.toContain('Ver clases');
    expect(text).not.toContain('Crear clase');
    expect(text).toContain('Campeonatos');
    expect(text).not.toContain('Administración');
    expect(text).toContain('Cerrar sesión');
    expect(settingsTrigger).not.toBeNull();
    expect(fixture.nativeElement.querySelector('nav')).not.toBeNull();
  });

  it('shows privileged training submenu entries for monitor roles', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter([]),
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
  });

  it('prioritizes administrative navigation and demotes operational links for admin roles', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter([]),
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

    const navText = fixture.nativeElement.querySelector('nav')?.textContent ?? '';

    expect(navText).toContain('Panel');
    expect(navText).toContain('Miembros');
    expect(navText).toContain('Reservas globales');
    expect(navText).toContain('Altas pendientes');
    expect(navText).not.toContain('Perfil');
    expect(navText).not.toContain('Entrenamiento');
    expect(navText).not.toContain('Reservas operativas');
    expect(fixture.nativeElement.textContent).toContain('Modo administración');
    expect(fixture.nativeElement.textContent).toContain('Accesos operativos secundarios');
    expect(fixture.nativeElement.textContent).toContain('Reservas operativas');
    expect(fixture.nativeElement.textContent).toContain('Perfil');
    expect(fixture.nativeElement.textContent).toContain('Cerrar sesión');
    expect(fixture.nativeElement.querySelector('.settings-trigger')).not.toBeNull();
  });

  it('opens and closes the settings menu on hover without requiring a click', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter([]),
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
      closeSubmenu: () => void;
    };

    fixture.detectChanges();

    expect(component.isSettingsMenuOpen()).toBe(false);

    component.handleMenuHover('settings-menu');
    fixture.detectChanges();

    expect(component.isSettingsMenuOpen()).toBe(true);
    expect(fixture.nativeElement.querySelector('.settings-entry').classList.contains('nav-entry--open')).toBe(true);

    component.closeSubmenu();
    fixture.detectChanges();

    expect(component.isSettingsMenuOpen()).toBe(false);
  });

  it('opens a privileged navigation submenu on hover and closes it on mouse leave', async () => {
    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter([]),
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
      closeSubmenu: () => void;
    };

    fixture.detectChanges();

    expect(component.isSubmenuOpen('/classes')).toBe(false);

    component.handleMenuHover('/classes');
    fixture.detectChanges();

    expect(component.isSubmenuOpen('/classes')).toBe(true);

    component.closeSubmenu();
    fixture.detectChanges();

    expect(component.isSubmenuOpen('/classes')).toBe(false);
  });
});
