import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import {
  AdminEditableAccountStatus,
  AdminMemberSummary,
  AdminUpdateMemberRequest
} from '../../../core/admin/admin.models';
import { AdminService } from '../../../core/admin/admin.service';
import {
  BOW_CATEGORY_OPTIONS,
  BOW_TYPE_OPTIONS,
  COMPETITION_CATEGORY_OPTIONS,
  MEMBER_TYPE_OPTIONS
} from '../../../shared/constants/member-options';
import { formatDate, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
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

  protected readonly searchControl = new FormControl('', { nonNullable: true });
  protected readonly currentInputValue = signal(this.searchControl.getRawValue());
  protected readonly members = signal<AdminMemberSummary[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly hasSearched = signal(false);
  protected readonly appliedQuery = signal('');
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly editingMemberId = signal<number | null>(null);
  protected readonly savingMemberId = signal<number | null>(null);
  protected readonly deletingMemberId = signal<number | null>(null);
  protected readonly normalizedSearchQuery = computed(() => this.normalizeQuery(this.currentInputValue()));
  protected readonly canSearch = computed(() => this.normalizedSearchQuery().length > 0 && !this.isLoading());
  protected readonly formatDate = formatDate;
  protected readonly formatEnum = formatEnum;
  protected readonly memberTypeOptions = MEMBER_TYPE_OPTIONS;
  protected readonly bowTypeOptions = BOW_TYPE_OPTIONS;
  protected readonly bowCategoryOptions = BOW_CATEGORY_OPTIONS;
  protected readonly competitionCategoryOptions = COMPETITION_CATEGORY_OPTIONS;
  protected readonly accountStatusOptions: readonly AdminEditableAccountStatus[] = ['ACTIVE', 'PENDING_APPROVAL', 'REJECTED'];
  protected readonly totals = computed(() => ({
    total: this.members().length,
    active: this.members().filter((member) => member.accountStatus === 'ACTIVE').length,
    pending: this.members().filter((member) => member.accountStatus === 'PENDING_APPROVAL').length
  }));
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
      this.errorMessage.set('Ingresá un nombre, apellido, correo o número de licencia para buscar en el directorio.');
      return;
    }

    this.appliedQuery.set(query);
    this.hasSearched.set(true);
    await this.loadMembers(query);
  }

  protected clearSearch(): void {
    console.log('[AdminMembersPage] clearing member search state');
    this.searchControl.setValue('');
    this.members.set([]);
    this.hasSearched.set(false);
    this.appliedQuery.set('');
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.closeEditFlow();
  }

  protected async loadMembers(query: string = this.appliedQuery()): Promise<void> {
    const normalizedQuery = this.normalizeQuery(query);

    console.log('[AdminMembersPage] preparing member request', {
      currentInputValue: this.currentInputValue(),
      normalizedQuery,
      appliedQuery: this.appliedQuery()
    });

    if (!normalizedQuery) {
      console.warn('[AdminMembersPage] request skipped because normalized query is empty');
      return;
    }

    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      console.log('[AdminMembersPage] request start', { normalizedQuery });
      const members = await this.adminService.listMembers(normalizedQuery);
      console.log('[AdminMembersPage] request success', {
        normalizedQuery,
        resultCount: members.length
      });
      this.members.set(members);
      this.closeEditFlow();
    } catch (error) {
      console.error('[AdminMembersPage] request error', {
        normalizedQuery,
        error
      });
      this.members.set([]);
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar el directorio de miembros en este momento.' }));
    } finally {
      this.isLoading.set(false);
    }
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
        competitionCategory: member.competitionCategory ?? ''
      },
      { emitEvent: false }
    );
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

  protected isDeleting(memberId: number): boolean {
    return this.deletingMemberId() === memberId;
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
      this.members.set(this.members().map((member) => (member.id === memberId ? updatedMember : member)));
      this.successMessage.set('El miembro se actualizó correctamente.');
      this.closeEditFlow();
    } catch (error) {
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden guardar los cambios del miembro en este momento.' }));
      this.savingMemberId.set(null);
    }
  }

  protected async deleteMember(member: AdminMemberSummary): Promise<void> {
    const confirmed = window.confirm(`¿Querés eliminar a ${member.firstName} ${member.lastName} del directorio activo?`);

    if (!confirmed) {
      return;
    }

    this.deletingMemberId.set(member.id);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    try {
      const response = await this.adminService.deleteMember(member.id);
      this.members.set(this.members().filter((currentMember) => currentMember.id !== member.id));
      if (this.editingMemberId() === member.id) {
        this.closeEditFlow();
      }
      this.successMessage.set(response.message);
    } catch (error) {
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede eliminar el miembro en este momento.' }));
    } finally {
      this.deletingMemberId.set(null);
    }
  }

  protected formatAccountStatus(value: string): string {
    if (value === 'DISABLED') {
      return 'Deshabilitado';
    }

    return formatEnum(value);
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
      competitionCategory: rawValue.competitionCategory || null
    };
  }

  private normalizeQuery(query: string): string {
    return query.trim().replace(/\s+/g, ' ');
  }

  private resolveEditableAccountStatus(accountStatus: string): AdminEditableAccountStatus {
    if (accountStatus === 'ACTIVE' || accountStatus === 'PENDING_APPROVAL' || accountStatus === 'REJECTED') {
      return accountStatus;
    }

    return 'ACTIVE';
  }
}
