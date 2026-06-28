import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { AuthService } from '../../../core/auth/auth.service';
import { APP_ENVIRONMENT } from '../../../core/config/app-environment.token';
import { resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface LoginForm {
  email: FormControl<string>;
  password: FormControl<string>;
}

@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent],
  templateUrl: './login-page.component.html',
  styleUrl: './login-page.component.scss'
})
export class LoginPageComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly activatedRoute = inject(ActivatedRoute);

  protected readonly apiBaseUrl = inject(APP_ENVIRONMENT).apiBaseUrl;
  protected readonly isSubmitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly form = new FormGroup<LoginForm>({
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email]
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    })
  });

  protected async submit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    try {
      await this.authService.login(this.form.getRawValue());

      const redirectTo = this.activatedRoute.snapshot.queryParamMap.get('redirectTo') ?? '/member/profile';
      await this.router.navigateByUrl(redirectTo);
    } catch (error) {
      this.errorMessage.set(
        resolveErrorMessage(error, {
          fallback: 'No se pudo iniciar sesión. Revisa tus credenciales e inténtalo nuevamente.',
          offlineMessage: 'No se puede conectar con el backend. Confirma que la API esté en ejecución y accesible desde el frontend.'
        })
      );
    } finally {
      this.isSubmitting.set(false);
    }
  }
}
