import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import { MemberProfile } from '../../../core/auth/auth.models';
import { AuthStateService } from '../../../core/auth/auth-state.service';
import { UpdateMemberProfileRequest } from '../../../core/member/member-profile.models';
import { MemberProfileService } from '../../../core/member/member-profile.service';
import {
  BOW_CATEGORY_OPTIONS,
  BOW_TYPE_OPTIONS,
  COMPETITION_CATEGORY_OPTIONS
} from '../../../shared/constants/member-options';
import { formatDate, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface ProfileForm {
  firstName: FormControl<string>;
  lastName: FormControl<string>;
  phone: FormControl<string>;
  bowType: FormControl<string>;
  bowCategory: FormControl<string>;
  competitionCategory: FormControl<string>;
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

  protected readonly member = this.authState.member;
  protected readonly roles = computed(() => this.member()?.roles ?? []);
  protected readonly fullName = computed(() => {
    const currentMember = this.member();

    if (!currentMember) {
      return 'Miembro autenticado';
    }

    return `${currentMember.firstName} ${currentMember.lastName}`.trim();
  });

  protected readonly bowTypeOptions = BOW_TYPE_OPTIONS;
  protected readonly bowCategoryOptions = BOW_CATEGORY_OPTIONS;
  protected readonly competitionCategoryOptions = COMPETITION_CATEGORY_OPTIONS;
  protected readonly formatDate = formatDate;
  protected readonly formatEnum = formatEnum;
  protected readonly isLoading = signal(false);
  protected readonly isSaving = signal(false);
  protected readonly loadErrorMessage = signal<string | null>(null);
  protected readonly saveErrorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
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

  constructor() {
    const currentMember = this.member();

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

  private buildRequest(): UpdateMemberProfileRequest {
    const rawValue = this.form.getRawValue();

    return {
      firstName: rawValue.firstName.trim(),
      lastName: rawValue.lastName.trim(),
      phone: rawValue.phone.trim(),
      bowType: rawValue.bowType || null,
      bowCategory: rawValue.bowCategory || null,
      competitionCategory: rawValue.competitionCategory || null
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
        competitionCategory: member.competitionCategory ?? ''
      },
      { emitEvent: false }
    );
  }

}
