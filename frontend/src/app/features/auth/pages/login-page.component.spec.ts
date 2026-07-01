import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, Router } from '@angular/router';
import { vi } from 'vitest';

import { AuthService } from '../../../core/auth/auth.service';
import { LoginPageComponent } from './login-page.component';

describe('LoginPageComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('redirects authenticated students to home when no redirect target is provided', async () => {
    const login = vi.fn(async () => ({ roles: ['ROLE_STUDENT'] }));
    const navigateByUrl = vi.fn(async () => true);

    await TestBed.configureTestingModule({
      imports: [LoginPageComponent],
      providers: [
        {
          provide: AuthService,
          useValue: { login }
        },
        {
          provide: Router,
          useValue: { navigateByUrl }
        },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: convertToParamMap({})
            }
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(LoginPageComponent);
    const component = fixture.componentInstance;

    component['form'].setValue({
      email: 'lucia@example.com',
      password: 'secret'
    });

    await component['submit']();

    expect(login).toHaveBeenCalledWith({
      email: 'lucia@example.com',
      password: 'secret'
    });
    expect(navigateByUrl).toHaveBeenCalledWith('/');
  });

  it('redirects authenticated admins to the admin panel when no redirect target is provided', async () => {
    const login = vi.fn(async () => ({ roles: ['ROLE_ADMIN'] }));
    const navigateByUrl = vi.fn(async () => true);

    await TestBed.configureTestingModule({
      imports: [LoginPageComponent],
      providers: [
        {
          provide: AuthService,
          useValue: { login }
        },
        {
          provide: Router,
          useValue: { navigateByUrl }
        },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: convertToParamMap({})
            }
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(LoginPageComponent);
    const component = fixture.componentInstance;

    component['form'].setValue({
      email: 'ana@example.com',
      password: 'secret'
    });

    await component['submit']();

    expect(navigateByUrl).toHaveBeenCalledWith('/admin');
  });

  it('preserves the explicit redirect target for admins', async () => {
    const login = vi.fn(async () => ({ roles: ['ROLE_ADMIN'] }));
    const navigateByUrl = vi.fn(async () => true);

    await TestBed.configureTestingModule({
      imports: [LoginPageComponent],
      providers: [
        {
          provide: AuthService,
          useValue: { login }
        },
        {
          provide: Router,
          useValue: { navigateByUrl }
        },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: convertToParamMap({ redirectTo: '/reservations?status=pending' })
            }
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(LoginPageComponent);
    const component = fixture.componentInstance;

    component['form'].setValue({
      email: 'ana@example.com',
      password: 'secret'
    });

    await component['submit']();

    expect(navigateByUrl).toHaveBeenCalledWith('/reservations?status=pending');
  });
});
