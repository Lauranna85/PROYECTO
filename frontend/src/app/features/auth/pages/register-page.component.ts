import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AbstractControl, FormControl, FormGroup, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { AuthService } from '../../../core/auth/auth.service';
import { RegisterMemberRequest, RegistrationResponse } from '../../../core/auth/auth.models';
import {
  BOW_TYPE_OPTIONS,
  COMPETITION_CATEGORY_OPTIONS,
  normalizeCompetitionCategorySelection,
  MEMBER_TYPE_OPTIONS,
  normalizeBowCategorySelection,
  resolveBowCategoryOptions,
  shouldShowBowCategoryChoice
} from '../../../shared/constants/member-options';
import { formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface RegisterForm {
  firstName: FormControl<string>;
  lastName: FormControl<string>;
  email: FormControl<string>;
  password: FormControl<string>;
  phone: FormControl<string>;
  birthDate: FormControl<string>;
  dni: FormControl<string>;
  licenseNumber: FormControl<string>;
  licenseExpiryDate: FormControl<string>;
  memberType: FormControl<string>;
  bowType: FormControl<string>;
  bowCategory: FormControl<string>;
  competitionCategory: FormControl<string>;
}

@Component({
  selector: 'app-register-page',
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent],
  templateUrl: './register-page.component.html',
  styleUrl: './register-page.component.scss'
})
export class RegisterPageComponent {
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly memberTypeOptions = MEMBER_TYPE_OPTIONS;
  protected readonly bowTypeOptions = BOW_TYPE_OPTIONS;
  protected readonly competitionCategoryOptions = COMPETITION_CATEGORY_OPTIONS;
  protected readonly formatEnum = formatEnum;
  protected readonly isSubmitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly registrationResult = signal<RegistrationResponse | null>(null);
  protected readonly shouldShowCompetitionCategory = signal(false);
  protected readonly shouldShowBowCategory = signal(false);
  protected readonly bowCategoryOptions = signal<readonly string[]>([]);
  protected readonly today = toIsoDate(new Date());
  protected readonly form = new FormGroup<RegisterForm>({
    firstName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    lastName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email]
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    phone: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    birthDate: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, pastDateValidator()]
    }),
    dni: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    licenseNumber: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    licenseExpiryDate: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    memberType: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    bowType: new FormControl('', {
      nonNullable: true
    }),
    bowCategory: new FormControl('', {
      nonNullable: true
    }),
    competitionCategory: new FormControl('', {
      nonNullable: true
    })
  });

  constructor() {
    const memberTypeControl = this.form.controls.memberType;
    const bowTypeControl = this.form.controls.bowType;
    const bowCategoryControl = this.form.controls.bowCategory;

    this.syncCompetitionCategoryField(memberTypeControl.value);
    this.syncBowCategoryField(bowTypeControl.value);
    memberTypeControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((value) => {
      this.syncCompetitionCategoryField(value);
    });
    bowTypeControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((value) => {
      this.syncBowCategoryField(value);
    });
    bowCategoryControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.syncBowCategoryField(bowTypeControl.value);
    });
  }

  protected async submit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    try {
      const result = await this.authService.register(this.buildRequest());
      this.registrationResult.set(result);
    } catch (error) {
      this.errorMessage.set(this.resolveRegistrationErrorMessage(error));
    } finally {
      this.isSubmitting.set(false);
    }
  }

  private buildRequest(): RegisterMemberRequest {
    const rawValue = this.form.getRawValue();

    return {
      firstName: rawValue.firstName.trim(),
      lastName: rawValue.lastName.trim(),
      email: rawValue.email.trim(),
      password: rawValue.password,
      phone: rawValue.phone.trim(),
      birthDate: rawValue.birthDate,
      dni: rawValue.dni.trim(),
      licenseNumber: rawValue.licenseNumber.trim(),
      licenseExpiryDate: rawValue.licenseExpiryDate,
      memberType: rawValue.memberType,
      bowType: rawValue.bowType || null,
      bowCategory: rawValue.bowCategory || null,
      competitionCategory: normalizeCompetitionCategorySelection(rawValue.competitionCategory) || null
    };
  }

  private syncCompetitionCategoryField(memberType: string): void {
    const shouldShowCompetitionCategory = memberType === 'STUDENT';

    this.shouldShowCompetitionCategory.set(shouldShowCompetitionCategory);

    if (!shouldShowCompetitionCategory && this.form.controls.competitionCategory.value) {
      this.form.controls.competitionCategory.reset('', { emitEvent: false });
    }
  }

  private syncBowCategoryField(bowType: string): void {
    this.shouldShowBowCategory.set(shouldShowBowCategoryChoice(bowType));
    this.bowCategoryOptions.set(resolveBowCategoryOptions(bowType));

    const bowCategoryControl = this.form.controls.bowCategory;
    const normalizedBowCategory = normalizeBowCategorySelection(bowType, bowCategoryControl.value);

    if (bowCategoryControl.value !== normalizedBowCategory) {
      bowCategoryControl.setValue(normalizedBowCategory, { emitEvent: false });
    }
  }

  private resolveRegistrationErrorMessage(error: unknown): string {
    const fallback =
      error instanceof HttpErrorResponse && error.status >= 500
        ? 'No se puede enviar el registro en este momento. Inténtalo nuevamente más tarde.'
        : 'No se pudo completar el registro. Revisa los datos enviados e inténtalo nuevamente.';

    return resolveErrorMessage(error, {
      fallback,
      offlineMessage: 'No se puede conectar con el backend. Confirma que la API esté en ejecución y accesible desde el frontend.'
    });
  }
}

function pastDateValidator(): ValidatorFn {
  return (control: AbstractControl<string>): ValidationErrors | null => {
    const value = control.value;

    if (!value) {
      return null;
    }

    const today = toIsoDate(new Date());
    return value < today ? null : { pastDate: true };
  };
}

function toIsoDate(date: Date): string {
  const offsetDate = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return offsetDate.toISOString().slice(0, 10);
}
