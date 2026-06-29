import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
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
});
