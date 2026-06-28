import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AuthService } from '../../../core/auth/auth.service';
import { APP_ENVIRONMENT } from '../../../core/config/app-environment.token';
import { RegisterPageComponent } from './register-page.component';

describe('RegisterPageComponent', () => {
  const register = vi.fn();

  beforeEach(() => {
    register.mockReset();
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('submits the backend registration contract and shows the pending approval success state', async () => {
    register.mockResolvedValue({
      memberId: 42,
      email: 'alice@example.com',
      accountStatus: 'PENDING_APPROVAL',
      memberType: 'STUDENT',
      roles: ['ROLE_STUDENT'],
      message: 'Registration request submitted successfully.'
    });

    await configureTestingModule();

    const fixture = TestBed.createComponent(RegisterPageComponent);
    fixture.detectChanges();

    fixture.componentInstance['form'].setValue({
      firstName: ' Alice ',
      lastName: ' Archer ',
      email: 'alice@example.com',
      password: 'PlainPassword1!',
      phone: ' 600123123 ',
      birthDate: '2000-01-01',
      dni: ' 12345678A ',
      licenseNumber: ' LIC-9 ',
      licenseExpiryDate: '2030-06-01',
      memberType: 'STUDENT',
      bowType: 'RECURVE',
      bowCategory: 'OLYMPIC',
      competitionCategory: 'U21'
    });

    await fixture.componentInstance['submit']();
    fixture.detectChanges();

    expect(register).toHaveBeenCalledWith({
      firstName: 'Alice',
      lastName: 'Archer',
      email: 'alice@example.com',
      password: 'PlainPassword1!',
      phone: '600123123',
      birthDate: '2000-01-01',
      dni: '12345678A',
      licenseNumber: 'LIC-9',
      licenseExpiryDate: '2030-06-01',
      memberType: 'STUDENT',
      bowType: 'RECURVE',
      bowCategory: 'OLYMPIC',
      competitionCategory: 'U21'
    });
    expect(fixture.nativeElement.textContent).toContain('Registro enviado');
    expect(fixture.nativeElement.textContent).toContain('Pendiente de aprobación');
    expect(fixture.nativeElement.textContent).toContain('debe ser aprobada por administración');
  });

  it('surfaces backend conflict errors', async () => {
    register.mockRejectedValue(
      new HttpErrorResponse({
        error: {
          message: "A member with email 'alice@example.com' already exists."
        },
        status: 409,
        statusText: 'Conflict'
      })
    );

    await configureTestingModule();

    const fixture = TestBed.createComponent(RegisterPageComponent);
    fixture.detectChanges();

    fixture.componentInstance['form'].patchValue({
      firstName: 'Alice',
      lastName: 'Archer',
      email: 'alice@example.com',
      password: 'PlainPassword1!',
      phone: '600123123',
      birthDate: '2000-01-01',
      dni: '12345678A',
      licenseNumber: 'LIC-9',
      licenseExpiryDate: '2030-06-01',
      memberType: 'STUDENT'
    });

    await fixture.componentInstance['submit']();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain("A member with email 'alice@example.com' already exists.");
  });

  async function configureTestingModule(): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [RegisterPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            register
          }
        },
        {
          provide: APP_ENVIRONMENT,
          useValue: {
            production: false,
            apiBaseUrl: 'http://localhost:8080/api/v1'
          }
        }
      ]
    }).compileComponents();
  }
});
