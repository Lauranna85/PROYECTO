import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { By } from '@angular/platform-browser';
import { vi } from 'vitest';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { MemberProfileService } from '../../../core/member/member-profile.service';
import { ProfilePageComponent } from './profile-page.component';

describe('ProfilePageComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('shows verified member data as read-only without exposing the member id panel', async () => {
    const member = {
      id: 12,
      firstName: 'Lucía',
      lastName: 'Pérez',
      email: 'lucia@example.com',
      phone: '123456789',
      birthDate: '1995-04-10',
      dni: '12345678',
      licenseNumber: 'ARQ-100',
      licenseExpiryDate: '2026-12-31',
      accountStatus: 'ACTIVE',
      memberType: 'STUDENT',
      bowType: 'RECURVE',
      bowCategory: 'SENIOR',
      competitionCategory: 'SENIOR',
      roles: ['ROLE_STUDENT']
    };

    await TestBed.configureTestingModule({
      imports: [ProfilePageComponent],
      providers: [
        {
          provide: AuthStateService,
          useValue: {
            member: signal(member)
          }
        },
        {
          provide: MemberProfileService,
          useValue: {
            loadProfile: vi.fn(async () => member),
            updateProfile: vi.fn(async () => member)
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(ProfilePageComponent);
    await fixture.whenStable();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;

    expect(text).toContain('Correo, DNI y licencia quedan en solo lectura');
    expect(text).toContain('Correo electrónico');
    expect(text).toContain('DNI');
    expect(text).toContain('Número de licencia');
    expect(text).not.toContain('ID del miembro');
    expect(text).not.toContain('Cursos de iniciación');
  });

  it('shows the reduced admin profile flow with verification messaging', async () => {
    const adminMember = {
      id: 1,
      firstName: 'Admin',
      lastName: 'Principal',
      email: 'admin@example.com',
      phone: '123456789',
      birthDate: null,
      dni: null,
      licenseNumber: null,
      licenseExpiryDate: null,
      accountStatus: 'ACTIVE',
      memberType: 'STUDENT',
      bowType: null,
      bowCategory: null,
      competitionCategory: null,
      roles: ['ROLE_ADMIN']
    };

    await TestBed.configureTestingModule({
      imports: [ProfilePageComponent],
      providers: [
        {
          provide: AuthStateService,
          useValue: {
            member: signal(adminMember)
          }
        },
        {
          provide: MemberProfileService,
          useValue: {
            loadProfile: vi.fn(async () => adminMember),
            updateProfile: vi.fn(),
            requestAdminContactChange: vi.fn(async () => ({
              deliveryMode: 'LOG_ONLY',
              destinationEmail: 'a***n@example.com',
              expiresAt: '2026-07-02T12:10:00',
              message: 'Código registrado en logs.'
            })),
            confirmAdminContactChange: vi.fn(async () => ({
              member: adminMember,
              message: 'Cambio aplicado.'
            }))
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(ProfilePageComponent);
    await fixture.whenStable();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;

    expect(text).toContain('Contacto editable del administrador');
    expect(text).toContain('Solicitar código');
    expect(text).toContain('confirmas el código de verificación de la solicitud actual');
    expect(text).toContain('Si el envío de correo todavía no está disponible');
    expect(text).not.toContain('DNI');
    expect(text).not.toContain('Número de licencia');
    expect(fixture.nativeElement.querySelector('.profile-layout')?.classList.contains('profile-layout--admin')).toBe(true);
  });

  it('keeps the confirm step honest when verification delivery is log-only', async () => {
    const adminMember = {
      id: 1,
      firstName: 'Admin',
      lastName: 'Principal',
      email: 'admin@example.com',
      phone: '123456789',
      birthDate: null,
      dni: null,
      licenseNumber: null,
      licenseExpiryDate: null,
      accountStatus: 'ACTIVE',
      memberType: 'STUDENT',
      bowType: null,
      bowCategory: null,
      competitionCategory: null,
      roles: ['ROLE_ADMIN']
    };

    const requestAdminContactChange = vi.fn(async () => ({
      deliveryMode: 'LOG_ONLY',
      destinationEmail: 'a***n@example.com',
      expiresAt: '2026-07-02T12:10:00',
      message: 'Código registrado en logs.'
    }));

    await TestBed.configureTestingModule({
      imports: [ProfilePageComponent],
      providers: [
        {
          provide: AuthStateService,
          useValue: {
            member: signal(adminMember)
          }
        },
        {
          provide: MemberProfileService,
          useValue: {
            loadProfile: vi.fn(async () => adminMember),
            updateProfile: vi.fn(),
            requestAdminContactChange,
            confirmAdminContactChange: vi.fn()
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(ProfilePageComponent);
    await fixture.whenStable();
    fixture.detectChanges();

    fixture.debugElement.query(By.css('form.profile-form')).triggerEventHandler('ngSubmit');
    await fixture.whenStable();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;

    expect(requestAdminContactChange).toHaveBeenCalled();
    expect(text).toContain('Introduce el código que aparece en los registros del servidor para a***n@example.com.');
    expect(text).toContain('10 minutos desde la solicitud');
    expect(text).not.toContain('Introduce el código enviado a a***n@example.com.');
  });

  it('renders disabled account status as baja in the member summary', async () => {
    const member = {
      id: 12,
      firstName: 'Lucía',
      lastName: 'Pérez',
      email: 'lucia@example.com',
      phone: '123456789',
      birthDate: '1995-04-10',
      dni: '12345678',
      licenseNumber: 'ARQ-100',
      licenseExpiryDate: '2026-12-31',
      accountStatus: 'DISABLED',
      memberType: 'STUDENT',
      bowType: 'RECURVE',
      bowCategory: 'SENIOR',
      competitionCategory: 'DISABLED',
      roles: ['ROLE_STUDENT']
    };

    await TestBed.configureTestingModule({
      imports: [ProfilePageComponent],
      providers: [
        {
          provide: AuthStateService,
          useValue: {
            member: signal(member)
          }
        },
        {
          provide: MemberProfileService,
          useValue: {
            loadProfile: vi.fn(async () => member),
            updateProfile: vi.fn(async () => member)
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(ProfilePageComponent);
    await fixture.whenStable();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;

    expect(text).toContain('Estado de la cuenta');
    expect(text).toContain('Baja');
    expect(text).not.toContain('Adaptado');
  });

  it('auto-fills non-recurve categories and hides the extra category selector', async () => {
    const updateProfile = vi.fn(async (request) => ({
      id: 12,
      firstName: request.firstName,
      lastName: request.lastName,
      email: 'lucia@example.com',
      phone: request.phone,
      birthDate: '1995-04-10',
      dni: '12345678',
      licenseNumber: 'ARQ-100',
      licenseExpiryDate: '2026-12-31',
      accountStatus: 'ACTIVE',
      memberType: 'STUDENT',
      bowType: request.bowType,
      bowCategory: request.bowCategory,
      competitionCategory: request.competitionCategory,
      roles: ['ROLE_STUDENT']
    }));
    const member = {
      id: 12,
      firstName: 'Lucía',
      lastName: 'Pérez',
      email: 'lucia@example.com',
      phone: '123456789',
      birthDate: '1995-04-10',
      dni: '12345678',
      licenseNumber: 'ARQ-100',
      licenseExpiryDate: '2026-12-31',
      accountStatus: 'ACTIVE',
      memberType: 'STUDENT',
      bowType: 'RECURVE',
      bowCategory: 'OLYMPIC',
      competitionCategory: 'SENIOR',
      roles: ['ROLE_STUDENT']
    };

    await TestBed.configureTestingModule({
      imports: [ProfilePageComponent],
      providers: [
        {
          provide: AuthStateService,
          useValue: {
            member: signal(member)
          }
        },
        {
          provide: MemberProfileService,
          useValue: {
            loadProfile: vi.fn(async () => member),
            updateProfile
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(ProfilePageComponent);
    await fixture.whenStable();
    fixture.detectChanges();

    fixture.componentInstance['form'].patchValue({ bowType: 'COMPOUND', bowCategory: '' });
    fixture.detectChanges();

    expect(fixture.componentInstance['form'].controls.bowCategory.value).toBe('COMPOUND');
    expect(fixture.nativeElement.textContent).not.toContain('Categoría de arco');

    await fixture.componentInstance['saveProfile']();

    expect(updateProfile).toHaveBeenCalledWith(
      expect.objectContaining({
        bowType: 'COMPOUND',
        bowCategory: 'COMPOUND'
      })
    );
  });
});
