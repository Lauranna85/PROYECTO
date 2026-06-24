import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import { ApiErrorResponse, MemberProfile } from '../../../core/auth/auth.models';
import { AuthStateService } from '../../../core/auth/auth-state.service';
import { UpdateMemberProfileRequest } from '../../../core/member/member-profile.models';
import { MemberProfileService } from '../../../core/member/member-profile.service';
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
      return 'Authenticated member';
    }

    return `${currentMember.firstName} ${currentMember.lastName}`.trim();
  });

  protected readonly bowTypeOptions = ['RECURVE', 'TRADITIONAL', 'COMPOUND'];
  protected readonly bowCategoryOptions = ['OLYMPIC', 'BAREBOW', 'TRADITIONAL', 'COMPOUND'];
  protected readonly competitionCategoryOptions = ['CADET', 'U15', 'U18', 'U21', 'VETERAN_OVER_50', 'NOVICE', 'DISABLED'];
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
      this.loadErrorMessage.set(this.resolveLoadErrorMessage(error));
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
      this.successMessage.set('Profile updated successfully.');
    } catch (error) {
      this.saveErrorMessage.set(this.resolveSaveErrorMessage(error));
    } finally {
      this.isSaving.set(false);
    }
  }

  protected formatValue(value: string | null): string {
    return value?.trim() ? value : 'Not provided';
  }

  protected formatDate(value: string | null): string {
    if (!value) {
      return 'Not provided';
    }

    return new Intl.DateTimeFormat('en-US', {
      year: 'numeric',
      month: 'short',
      day: 'numeric'
    }).format(new Date(`${value}T00:00:00`));
  }

  protected formatEnum(value: string | null): string {
    if (!value) {
      return 'Not provided';
    }

    return value
      .toLowerCase()
      .split('_')
      .map((segment) => segment.charAt(0).toUpperCase() + segment.slice(1))
      .join(' ');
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

  private resolveLoadErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const apiError = error.error as ApiErrorResponse | null;

      if (apiError?.message) {
        return apiError.message;
      }

      if (error.status === 0) {
        return 'Unable to reach the backend while loading the profile.';
      }
    }

    return 'Unable to load the authenticated member profile right now.';
  }

  private resolveSaveErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const apiError = error.error as ApiErrorResponse | null;

      if (apiError?.message) {
        return apiError.message;
      }

      if (error.status === 0) {
        return 'Unable to reach the backend while saving the profile.';
      }
    }

    return 'Unable to save profile changes right now.';
  }
}
