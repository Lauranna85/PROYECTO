import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, Router } from '@angular/router';
import { vi } from 'vitest';

import { AuthService } from '../../../core/auth/auth.service';
import { LoginPageComponent } from './login-page.component';

describe('LoginPageComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('redirects authenticated members to home when no redirect target is provided', async () => {
    const login = vi.fn(async () => undefined);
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
});
