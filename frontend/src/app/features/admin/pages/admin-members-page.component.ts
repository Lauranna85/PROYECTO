import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import {
  AdminEditableAccountStatus,
  AdminMemberSummary,
  AdminUpdateMemberRequest
} from '../../../core/admin/admin.models';
import { AdminService } from '../../../core/admin/admin.service';
import {
  BOW_TYPE_OPTIONS,
  COMPETITION_CATEGORY_OPTIONS,
  normalizeCompetitionCategorySelection,
  MEMBER_TYPE_OPTIONS,
  normalizeBowCategorySelection,
  resolveBowCategoryOptions,
  shouldShowBowCategoryChoice
} from '../../../shared/constants/member-options';
import { formatAccountStatus, formatDate, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface AdminMemberEditForm {
  firstName: FormControl<string>;
  lastName: FormControl<string>;
  email: FormControl<string>;
  phone: FormControl<string>;
  dni: FormControl<string>;
  birthDate: FormControl<string>;
  licenseNumber: FormControl<string>;
  licenseExpiryDate: FormControl<string>;
  memberType: FormControl<string>;
  accountStatus: FormControl<AdminEditableAccountStatus>;
  bowType: FormControl<string>;
  bowCategory: FormControl<string>;
  competitionCategory: FormControl<string>;
}

@Component({
  selector: 'app-admin-members-page',
  imports: [ReactiveFormsModule, SectionCardComponent],
  templateUrl: './admin-members-page.component.html',
  styleUrl: './admin-members-page.component.scss'
})
export class AdminMembersPageComponent {
  private readonly adminService = inject(AdminService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly searchControl = new FormControl('', { nonNullable: true });
  protected readonly currentInputValue = signal(this.searchControl.getRawValue());
  protected readonly members = signal<AdminMemberSummary[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly hasSearched = signal(false);
  protected readonly appliedQuery = signal('');
  protected readonly currentPage = signal(0);
  protected readonly hasMoreMembers = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly editingMemberId = signal<number | null>(null);
  protected readonly savingMemberId = signal<number | null>(null);
  protected readonly disablingMemberId = signal<number | null>(null);
  protected readonly normalizedSearchQuery = computed(() => this.normalizeQuery(this.currentInputValue()));
  protected readonly canSearch = computed(() => this.normalizedSearchQuery().length > 0 && !this.isLoading());
  protected readonly formatDate = formatDate;
  protected readonly formatEnum = formatEnum;
  protected readonly formatAccountStatus = formatAccountStatus;
  protected readonly memberTypeOptions = MEMBER_TYPE_OPTIONS;
  protected readonly bowTypeOptions = BOW_TYPE_OPTIONS;
  protected readonly bowCategoryOptions = signal<readonly string[]>([]);
  protected readonly competitionCategoryOptions = COMPETITION_CATEGORY_OPTIONS;
  protected readonly shouldShowBowCategory = signal(false);
  protected readonly accountStatusOptions: readonly AdminEditableAccountStatus[] = ['ACTIVE', 'DISABLED'];
  protected readonly editForm = new FormGroup<AdminMemberEditForm>({
    firstName: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    lastName: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
    phone: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    dni: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    birthDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    licenseNumber: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    licenseExpiryDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    memberType: new FormControl('STUDENT', { nonNullable: true, validators: [Validators.required] }),
    accountStatus: new FormControl<AdminEditableAccountStatus>('ACTIVE', { nonNullable: true, validators: [Validators.required] }),
    bowType: new FormControl('', { nonNullable: true }),
    bowCategory: new FormControl('', { nonNullable: true }),
    competitionCategory: new FormControl('', { nonNullable: true })
  });

  constructor() {
    const bowTypeControl = this.editForm.controls.bowType;

    this.syncBowCategoryField(bowTypeControl.value);
    this.searchControl.valueChanges.pipe(takeUntilDestroyed()).subscribe((value) => {
      const currentValue = value ?? '';
      const normalizedQuery = this.normalizeQuery(currentValue);

      this.currentInputValue.set(currentValue);

      console.log('[AdminMembersPage] search input changed', {
        currentInputValue: currentValue,
        normalizedQuery,
        canSearch: normalizedQuery.length > 0
      });
    });
    this.editForm.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.syncBowCategoryField(this.editForm.controls.bowType.getRawValue());
    });
    void this.loadMembers('', 0);
  }

  protected async searchMembers(): Promise<void> {
    const currentInputValue = this.searchControl.getRawValue();
    const query = this.normalizeQuery(currentInputValue);

    console.log('[AdminMembersPage] search triggered', {
      currentInputValue,
      normalizedQuery: query
    });

    if (!query) {
      console.warn('[AdminMembersPage] search blocked because query is empty after normalization');
      this.members.set([]);
      this.hasSearched.set(false);
      this.appliedQuery.set('');
      this.errorMessage.set('Introduce un nombre, apellido, correo o número de licencia para buscar en el directorio.');
      return;
    }

    this.appliedQuery.set(query);
    this.hasSearched.set(true);
    await this.loadMembers(query, 0);
  }

  protected clearSearch(): void {
    console.log('[AdminMembersPage] clearing member search state');
    this.searchControl.setValue('');
    this.members.set([]);
    this.hasSearched.set(false);
    this.appliedQuery.set('');
    this.currentPage.set(0);
    this.hasMoreMembers.set(false);
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.closeEditFlow();
  }

  protected async loadMembers(query: string = this.appliedQuery(), page = 0, append = false): Promise<void> {
    const normalizedQuery = this.normalizeQuery(query);

    console.log('[AdminMembersPage] preparing member request', {
      currentInputValue: this.currentInputValue(),
      normalizedQuery,
      appliedQuery: this.appliedQuery()
    });

    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      console.log('[AdminMembersPage] request start', { normalizedQuery });
      const response = await this.adminService.listMembers(normalizedQuery, page);
      console.log('[AdminMembersPage] request success', {
        normalizedQuery,
        resultCount: response.items.length
      });
      this.members.update((members) => append ? this.appendUniqueMembers(members, response.items) : response.items);
      this.currentPage.set(page);
      this.hasMoreMembers.set(response.hasMore);
      this.hasSearched.set(true);
      this.closeEditFlow();
    } catch (error) {
      console.error('[AdminMembersPage] request error', {
        normalizedQuery,
        error
      });
      if (!append) {
        this.members.set([]);
        this.hasMoreMembers.set(false);
      }
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar el directorio de miembros en este momento.' }));
    } finally {
      this.isLoading.set(false);
    }
  }

  protected async loadMoreMembers(): Promise<void> {
    if (!this.hasMoreMembers() || this.isLoading()) {
      return;
    }

    await this.loadMembers(this.appliedQuery(), this.currentPage() + 1, true);
  }

  protected openEditFlow(member: AdminMemberSummary): void {
    this.editingMemberId.set(member.id);
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.editForm.reset(
      {
        firstName: member.firstName,
        lastName: member.lastName,
        email: member.email,
        phone: member.phone ?? '',
        dni: member.dni,
        birthDate: member.birthDate ?? '',
        licenseNumber: member.licenseNumber ?? '',
        licenseExpiryDate: member.licenseExpiryDate ?? '',
        memberType: member.memberType,
         accountStatus: this.resolveEditableAccountStatus(member.accountStatus),
        bowType: member.bowType ?? '',
        bowCategory: member.bowCategory ?? '',
        competitionCategory: normalizeCompetitionCategorySelection(member.competitionCategory)
      },
      { emitEvent: false }
    );
    this.syncBowCategoryField(member.bowType ?? '');
  }

  protected closeEditFlow(): void {
    this.editingMemberId.set(null);
    this.savingMemberId.set(null);
  }

  protected isEditing(memberId: number): boolean {
    return this.editingMemberId() === memberId;
  }

  protected isSaving(memberId: number): boolean {
    return this.savingMemberId() === memberId;
  }

  protected isDisabling(memberId: number): boolean {
    return this.disablingMemberId() === memberId;
  }

  protected async saveMember(memberId: number): Promise<void> {
    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      return;
    }

    this.savingMemberId.set(memberId);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    try {
      const updatedMember = await this.adminService.updateMember(memberId, this.buildEditRequest());
      if (updatedMember.accountStatus === 'DISABLED') {
        this.members.set(this.members().filter((member) => member.id !== memberId));
      } else {
        this.members.set(this.members().map((member) => (member.id === memberId ? updatedMember : member)));
      }
      this.successMessage.set('El miembro se actualizó correctamente.');
      this.closeEditFlow();
    } catch (error) {
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden guardar los cambios del miembro en este momento.' }));
      this.savingMemberId.set(null);
    }
  }

  protected async disableMember(member: AdminMemberSummary): Promise<void> {
    const confirmed = window.confirm(`¿Quieres dar de baja a ${member.firstName} ${member.lastName} para retirarlo del directorio activo?`);

    if (!confirmed) {
      return;
    }

    this.disablingMemberId.set(member.id);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    try {
      const response = await this.adminService.disableMember(member.id);
      this.members.set(this.members().filter((currentMember) => currentMember.id !== member.id));
      if (this.editingMemberId() === member.id) {
        this.closeEditFlow();
      }
      this.successMessage.set(response.message);
    } catch (error) {
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede dar de baja al miembro en este momento.' }));
    } finally {
      this.disablingMemberId.set(null);
    }
  }

  protected formatRoles(roles: readonly string[]): string {
    if (!roles.length) {
      return 'Sin rol visible';
    }

    return roles.map((role) => formatEnum(role.replace('ROLE_', ''))).join(', ');
  }

  private buildEditRequest(): AdminUpdateMemberRequest {
    const rawValue = this.editForm.getRawValue();

    return {
      firstName: rawValue.firstName.trim(),
      lastName: rawValue.lastName.trim(),
      email: rawValue.email.trim(),
      phone: rawValue.phone.trim(),
      dni: rawValue.dni.trim(),
      birthDate: rawValue.birthDate,
      licenseNumber: rawValue.licenseNumber.trim(),
      licenseExpiryDate: rawValue.licenseExpiryDate,
      memberType: rawValue.memberType,
      accountStatus: rawValue.accountStatus,
      bowType: rawValue.bowType || null,
      bowCategory: rawValue.bowCategory || null,
      competitionCategory: normalizeCompetitionCategorySelection(rawValue.competitionCategory) || null
    };
  }

  private normalizeQuery(query: string): string {
    return query.trim().replace(/\s+/g, ' ');
  }

  private appendUniqueMembers(
    existingMembers: readonly AdminMemberSummary[],
    incomingMembers: readonly AdminMemberSummary[]
  ): AdminMemberSummary[] {
    const memberIds = new Set(existingMembers.map((member) => member.id));

    return [...existingMembers, ...incomingMembers.filter((member) => {
      if (memberIds.has(member.id)) {
        return false;
      }

      memberIds.add(member.id);
      return true;
    })];
  }

  private resolveEditableAccountStatus(accountStatus: string): AdminEditableAccountStatus {
    if (accountStatus === 'ACTIVE' || accountStatus === 'DISABLED') {
      return accountStatus;
    }

    return 'ACTIVE';
  }

  private syncBowCategoryField(bowType: string): void {
    this.shouldShowBowCategory.set(shouldShowBowCategoryChoice(bowType));
    this.bowCategoryOptions.set(resolveBowCategoryOptions(bowType));

    const bowCategoryControl = this.editForm.controls.bowCategory;
    const normalizedBowCategory = normalizeBowCategorySelection(bowType, bowCategoryControl.value);

    if (bowCategoryControl.value !== normalizedBowCategory) {
      bowCategoryControl.setValue(normalizedBowCategory, { emitEvent: false });
    }
  }
}
