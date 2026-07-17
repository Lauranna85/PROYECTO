import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AuthService } from '../../../core/auth/auth.service';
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
    expect(fixture.nativeElement.textContent).toContain('revisará tu solicitud antes de habilitar el acceso');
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

  it('hides and clears competition category for monitor registrations', async () => {
    register.mockResolvedValue({
      memberId: 77,
      email: 'monitor@example.com',
      accountStatus: 'PENDING_APPROVAL',
      memberType: 'MONITOR',
      roles: ['ROLE_MONITOR'],
      message: 'Registration request submitted successfully.'
    });

    await configureTestingModule();

    const fixture = TestBed.createComponent(RegisterPageComponent);
    fixture.detectChanges();

    fixture.componentInstance['form'].patchValue({
      firstName: 'Morgan',
      lastName: 'Coach',
      email: 'monitor@example.com',
      password: 'PlainPassword1!',
      phone: '600123123',
      birthDate: '1990-01-01',
      dni: '12345678A',
      licenseNumber: 'LIC-10',
      licenseExpiryDate: '2030-06-01',
      memberType: 'STUDENT',
      competitionCategory: 'U21'
    });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Categoría de competición');

    fixture.componentInstance['form'].patchValue({ memberType: 'MONITOR' });
    fixture.detectChanges();

    expect(fixture.componentInstance['form'].controls.competitionCategory.value).toBe('');
    expect(fixture.nativeElement.textContent).not.toContain('Categoría de competición');

    await fixture.componentInstance['submit']();

    expect(register).toHaveBeenCalledWith(
      expect.objectContaining({
        memberType: 'MONITOR',
        competitionCategory: null
      })
    );
  });

  it('auto-fills traditional and compound categories while only prompting recurve subcategories', async () => {
    await configureTestingModule();

    const fixture = TestBed.createComponent(RegisterPageComponent);
    fixture.detectChanges();

    fixture.componentInstance['form'].patchValue({ bowType: 'TRADITIONAL', bowCategory: '' });
    fixture.detectChanges();

    expect(fixture.componentInstance['form'].controls.bowCategory.value).toBe('TRADITIONAL');
    expect(fixture.nativeElement.textContent).not.toContain('Categoría de arco');

    fixture.componentInstance['form'].patchValue({ bowType: 'RECURVE', bowCategory: 'COMPOUND' });
    fixture.detectChanges();

    const options = Array.from(fixture.nativeElement.querySelectorAll('select[formcontrolname="bowCategory"] option')).map(
      (option) => (option as HTMLOptionElement).value
    );

    expect(fixture.componentInstance['form'].controls.bowCategory.value).toBe('');
    expect(options).toEqual(['', 'OLYMPIC', 'BAREBOW']);

    fixture.componentInstance['form'].patchValue({ bowType: 'COMPOUND' });
    fixture.detectChanges();

    expect(fixture.componentInstance['form'].controls.bowCategory.value).toBe('COMPOUND');
    expect(fixture.nativeElement.textContent).not.toContain('Categoría de arco');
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
        }
      ]
    }).compileComponents();
  }
});
