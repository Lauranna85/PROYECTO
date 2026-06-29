import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { AuthService } from '../auth/auth.service';
import { AuthStateService } from '../auth/auth-state.service';
import { AppShellComponent } from './app-shell.component';

describe('AppShellComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('hides member navigation for guests', async () => {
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
    expect(text).not.toContain('Perfil');
    expect(text).not.toContain('Reservas');
    expect(text).not.toContain('Clases');
    expect(text).not.toContain('Campeonatos');
    expect(text).not.toContain('Administración');
    expect(fixture.nativeElement.querySelector('nav')).toBeNull();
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

    expect(text).toContain('Perfil');
    expect(text).toContain('Reservas');
    expect(text).toContain('Clases');
    expect(text).toContain('Campeonatos');
    expect(text).not.toContain('Administración');
    expect(text).toContain('Cerrar sesión');
    expect(fixture.nativeElement.querySelector('nav')).not.toBeNull();
  });
});
