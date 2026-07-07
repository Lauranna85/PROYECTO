import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { authTokenInterceptor } from '../auth/auth.interceptor';
import { MemberProfile } from '../auth/auth.models';
import { AuthStateService } from '../auth/auth-state.service';
import { AuthStorageService } from '../auth/auth-storage.service';
import { MemberProfileService } from './member-profile.service';

const memberProfile: MemberProfile = {
  id: 7,
  firstName: 'Alex',
  lastName: 'Member',
  email: 'member@example.com',
  phone: '555-0100',
  birthDate: '1995-07-03',
  dni: '12345678A',
  licenseNumber: 'LIC-2026-01',
  licenseExpiryDate: '2026-12-31',
  accountStatus: 'ACTIVE',
  memberType: 'STUDENT',
  bowType: 'RECURVE',
  bowCategory: 'OLYMPIC',
  competitionCategory: 'U21',
  roles: ['ROLE_STUDENT']
};

describe('MemberProfileService', () => {
  let memberProfileService: MemberProfileService;
  let authState: AuthStateService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        AuthStorageService,
        AuthStateService,
        MemberProfileService,
        provideHttpClient(withInterceptors([authTokenInterceptor])),
        provideHttpClientTesting(),
        {
          provide: APP_ENVIRONMENT,
          useValue: {
            production: false,
            apiBaseUrl: 'http://localhost:8080/api/v1'
          }
        }
      ]
    });

    memberProfileService = TestBed.inject(MemberProfileService);
    authState = TestBed.inject(AuthStateService);
    httpTestingController = TestBed.inject(HttpTestingController);

    authState.setTokens({
      accessToken: 'access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });
  });

  afterEach(() => {
    try {
      httpTestingController.verify();
    } finally {
      localStorage.clear();
      TestBed.resetTestingModule();
    }
  });

  it('loads the current member profile and syncs auth state', async () => {
    const profilePromise = memberProfileService.loadProfile();

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/members/me');
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    request.flush(memberProfile);

    await expect(profilePromise).resolves.toEqual(memberProfile);
    expect(authState.member()).toEqual(memberProfile);
  });

  it('updates the current member profile and syncs auth state', async () => {
    const updatedProfile: MemberProfile = {
      ...memberProfile,
      phone: '555-0199',
      bowType: 'COMPOUND',
      bowCategory: 'COMPOUND',
      competitionCategory: 'NOVICE'
    };

    const updatePromise = memberProfileService.updateProfile({
      firstName: 'Alex',
      lastName: 'Member',
      phone: '555-0199',
      bowType: 'COMPOUND',
      bowCategory: 'COMPOUND',
      competitionCategory: 'NOVICE'
    });

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/members/me');
    expect(request.request.method).toBe('PUT');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    expect(request.request.body).toEqual({
      firstName: 'Alex',
      lastName: 'Member',
      phone: '555-0199',
      bowType: 'COMPOUND',
      bowCategory: 'COMPOUND',
      competitionCategory: 'NOVICE'
    });
    request.flush(updatedProfile);

    await expect(updatePromise).resolves.toEqual(updatedProfile);
    expect(authState.member()).toEqual(updatedProfile);
  });

  it('requests an admin contact-change verification code without mutating auth state', async () => {
    authState.setMember({
      ...memberProfile,
      roles: ['ROLE_ADMIN'],
      dni: null,
      birthDate: null,
      licenseNumber: null,
      licenseExpiryDate: null,
      bowType: null,
      bowCategory: null,
      competitionCategory: null
    });

    const requestPromise = memberProfileService.requestAdminContactChange({
      email: 'admin.updated@example.com',
      phone: '555-0199'
    });

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/admin/profile/contact-change/request');
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    expect(request.request.body).toEqual({
      email: 'admin.updated@example.com',
      phone: '555-0199'
    });
    request.flush({
      deliveryMode: 'LOG_ONLY',
      destinationEmail: 'a***n@example.com',
      expiresAt: '2026-07-02T12:10:00',
      message: 'Código registrado en logs.'
    });

    await expect(requestPromise).resolves.toEqual({
      deliveryMode: 'LOG_ONLY',
      destinationEmail: 'a***n@example.com',
      expiresAt: '2026-07-02T12:10:00',
      message: 'Código registrado en logs.'
    });
    expect(authState.member()?.email).toBe('member@example.com');
  });

  it('confirms an admin contact-change verification and syncs auth state', async () => {
    const adminProfile: MemberProfile = {
      ...memberProfile,
      email: 'admin@example.com',
      roles: ['ROLE_ADMIN'],
      dni: null,
      birthDate: null,
      licenseNumber: null,
      licenseExpiryDate: null,
      bowType: null,
      bowCategory: null,
      competitionCategory: null
    };
    authState.setMember(adminProfile);

    const confirmPromise = memberProfileService.confirmAdminContactChange({ code: '123456' });

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/admin/profile/contact-change/confirm');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ code: '123456' });
    request.flush({
      member: {
        ...adminProfile,
        email: 'admin.updated@example.com',
        phone: '555-0199'
      },
      message: 'Cambio aplicado.'
    });

    await expect(confirmPromise).resolves.toEqual({
      member: {
        ...adminProfile,
        email: 'admin.updated@example.com',
        phone: '555-0199'
      },
      message: 'Cambio aplicado.'
    });
    expect(authState.member()?.email).toBe('admin.updated@example.com');
  });
});
