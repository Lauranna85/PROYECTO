import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import { MemberProfile } from '../../../core/auth/auth.models';
import { AuthStateService } from '../../../core/auth/auth-state.service';
import {
  AdminContactChangeRequestResponse,
  UpdateMemberProfileRequest
} from '../../../core/member/member-profile.models';
import { MemberProfileService } from '../../../core/member/member-profile.service';
import {
  BOW_TYPE_OPTIONS,
  COMPETITION_CATEGORY_OPTIONS,
  normalizeCompetitionCategorySelection,
  normalizeBowCategorySelection,
  resolveBowCategoryOptions,
  shouldShowBowCategoryChoice
} from '../../../shared/constants/member-options';
import { formatAccountStatus, formatDate, formatDateTime, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface ProfileForm {
  firstName: FormControl<string>;
  lastName: FormControl<string>;
  phone: FormControl<string>;
  bowType: FormControl<string>;
  bowCategory: FormControl<string>;
  competitionCategory: FormControl<string>;
}

interface AdminContactForm {
  email: FormControl<string>;
  phone: FormControl<string>;
}

interface AdminVerificationForm {
  code: FormControl<string>;
}

@Component({
  selector: 'app-profile-page',
  imports: [ReactiveFormsModule, SectionCardComponent],
  templateUrl: './profile-page.component.html',
  styleUrl: './profile-page.component.scss'
})
export class ProfilePageComponent {
  private readonly authState = inject(AuthStateService);
  private readonly memberProfileService = inject(MemberProfileService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly member = this.authState.member;
  protected readonly roles = computed(() => this.member()?.roles ?? []);
  protected readonly isAdmin = computed(() => this.roles().includes('ROLE_ADMIN'));
  protected readonly fullName = computed(() => {
    const currentMember = this.member();

    if (!currentMember) {
      return 'Miembro autenticado';
    }

    return `${currentMember.firstName} ${currentMember.lastName}`.trim();
  });

  protected readonly bowTypeOptions = BOW_TYPE_OPTIONS;
  protected readonly bowCategoryOptions = signal<readonly string[]>([]);
  protected readonly competitionCategoryOptions = COMPETITION_CATEGORY_OPTIONS;
  protected readonly shouldShowBowCategory = signal(false);
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;
  protected readonly formatAccountStatus = formatAccountStatus;
  protected readonly formatEnum = formatEnum;
  protected readonly isLoading = signal(false);
  protected readonly isSaving = signal(false);
  protected readonly isConfirming = signal(false);
  protected readonly loadErrorMessage = signal<string | null>(null);
  protected readonly saveErrorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly pendingAdminRequest = signal<AdminContactChangeRequestResponse | null>(null);
  protected readonly form = new FormGroup<ProfileForm>({
    firstName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    lastName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    phone: new FormControl('', {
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
  protected readonly adminContactForm = new FormGroup<AdminContactForm>({
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email]
    }),
    phone: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    })
  });
  protected readonly adminVerificationForm = new FormGroup<AdminVerificationForm>({
    code: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required]
    })
  });

  constructor() {
    const currentMember = this.member();
    const bowTypeControl = this.form.controls.bowType;
    const bowCategoryControl = this.form.controls.bowCategory;

    this.syncBowCategoryField(bowTypeControl.value);
    bowTypeControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((value) => {
      this.syncBowCategoryField(value);
    });
    bowCategoryControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.syncBowCategoryField(bowTypeControl.value);
    });

    if (currentMember) {
      this.syncForm(currentMember);
    }

    void this.loadProfile();
  }

  protected async loadProfile(): Promise<void> {
    this.isLoading.set(true);
    this.loadErrorMessage.set(null);

    try {
      const member = await this.memberProfileService.loadProfile();
      this.syncForm(member);
    } catch (error) {
      this.loadErrorMessage.set(
        resolveErrorMessage(error, {
          fallback: 'No se puede cargar el perfil del miembro autenticado en este momento.',
          offlineMessage: 'No se puede conectar con el backend mientras se carga el perfil.'
        })
      );
    } finally {
      this.isLoading.set(false);
    }
  }

  protected async saveProfile(): Promise<void> {
    if (this.isAdmin()) {
      await this.requestAdminContactChange();
      return;
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSaving.set(true);
    this.saveErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const member = await this.memberProfileService.updateProfile(this.buildRequest());
      this.syncForm(member);
      this.successMessage.set('El perfil se actualizó correctamente.');
    } catch (error) {
      this.saveErrorMessage.set(
        resolveErrorMessage(error, {
          fallback: 'No se pueden guardar los cambios del perfil en este momento.',
          offlineMessage: 'No se puede conectar con el backend mientras se guarda el perfil.'
        })
      );
    } finally {
      this.isSaving.set(false);
    }
  }

  protected formatValue(value: string | null): string {
    return value?.trim() ? value : 'No informado';
  }

  protected async confirmAdminContactChange(): Promise<void> {
    if (this.adminVerificationForm.invalid) {
      this.adminVerificationForm.markAllAsTouched();
      return;
    }

    this.isConfirming.set(true);
    this.saveErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const response = await this.memberProfileService.confirmAdminContactChange({
        code: this.adminVerificationForm.controls.code.getRawValue().trim()
      });
      this.syncForm(response.member);
      this.pendingAdminRequest.set(null);
      this.adminVerificationForm.reset({ code: '' }, { emitEvent: false });
      this.successMessage.set(response.message);
    } catch (error) {
      this.saveErrorMessage.set(
        resolveErrorMessage(error, {
          fallback: 'No se puede confirmar el cambio de contacto del administrador en este momento.',
          offlineMessage: 'No se puede conectar con el backend mientras se confirma el cambio de contacto.'
        })
      );
    } finally {
      this.isConfirming.set(false);
    }
  }

  protected isLogOnlyVerification(request: AdminContactChangeRequestResponse): boolean {
    return request.deliveryMode === 'LOG_ONLY';
  }

  protected formatVerificationExpiry(expiresAt: string): string {
    return `${formatDateTime(expiresAt, 'Pronto')} (10 minutos desde la solicitud)`;
  }

  private buildRequest(): UpdateMemberProfileRequest {
    const rawValue = this.form.getRawValue();

    return {
      firstName: rawValue.firstName.trim(),
      lastName: rawValue.lastName.trim(),
      phone: rawValue.phone.trim(),
      bowType: rawValue.bowType || null,
      bowCategory: rawValue.bowCategory || null,
      competitionCategory: normalizeCompetitionCategorySelection(rawValue.competitionCategory) || null
    };
  }

  private syncForm(member: MemberProfile): void {
    this.form.reset(
      {
        firstName: member.firstName,
        lastName: member.lastName,
        phone: member.phone ?? '',
        bowType: member.bowType ?? '',
        bowCategory: member.bowCategory ?? '',
        competitionCategory: normalizeCompetitionCategorySelection(member.competitionCategory)
      },
      { emitEvent: false }
    );

    this.syncBowCategoryField(member.bowType ?? '');

    this.adminContactForm.reset(
      {
        email: member.email,
        phone: member.phone ?? ''
      },
      { emitEvent: false }
    );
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

  private async requestAdminContactChange(): Promise<void> {
    if (this.adminContactForm.invalid) {
      this.adminContactForm.markAllAsTouched();
      return;
    }

    this.isSaving.set(true);
    this.saveErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const response = await this.memberProfileService.requestAdminContactChange({
        email: this.adminContactForm.controls.email.getRawValue().trim(),
        phone: this.adminContactForm.controls.phone.getRawValue().trim()
      });
      this.pendingAdminRequest.set(response);
      this.adminVerificationForm.reset({ code: '' }, { emitEvent: false });
      this.successMessage.set(response.message);
    } catch (error) {
      this.saveErrorMessage.set(
        resolveErrorMessage(error, {
          fallback: 'No se puede iniciar la verificación del cambio de contacto en este momento.',
          offlineMessage: 'No se puede conectar con el backend mientras se solicita el código de verificación.'
        })
      );
    } finally {
      this.isSaving.set(false);
    }
  }

}
