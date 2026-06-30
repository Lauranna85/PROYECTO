import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminMemberSummary } from '../../../core/admin/admin.models';
import { formatDate, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

@Component({
  selector: 'app-admin-members-page',
  imports: [ReactiveFormsModule, SectionCardComponent],
  templateUrl: './admin-members-page.component.html',
  styleUrl: './admin-members-page.component.scss'
})
export class AdminMembersPageComponent implements OnInit {
  private readonly adminService = inject(AdminService);

  protected readonly searchControl = new FormControl('', { nonNullable: true });
  protected readonly members = signal<AdminMemberSummary[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly hasSearched = signal(false);
  protected readonly appliedQuery = signal('');
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly formatDate = formatDate;
  protected readonly formatEnum = formatEnum;
  protected readonly totals = computed(() => ({
    total: this.members().length,
    active: this.members().filter((member) => member.accountStatus === 'ACTIVE').length,
    pending: this.members().filter((member) => member.accountStatus === 'PENDING_APPROVAL').length
  }));

  ngOnInit(): void {}

  protected async searchMembers(): Promise<void> {
    const query = this.searchControl.getRawValue().trim();

    if (!query) {
      this.members.set([]);
      this.hasSearched.set(false);
      this.appliedQuery.set('');
      this.errorMessage.set('Ingresá un nombre, apellido o número de licencia para buscar en el directorio.');
      return;
    }

    this.appliedQuery.set(query);
    this.hasSearched.set(true);
    await this.loadMembers(query);
  }

  protected clearSearch(): void {
    this.searchControl.setValue('');
    this.members.set([]);
    this.hasSearched.set(false);
    this.appliedQuery.set('');
    this.errorMessage.set(null);
  }

  protected async loadMembers(query: string = this.appliedQuery()): Promise<void> {
    if (!query.trim()) {
      return;
    }

    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      this.members.set(await this.adminService.listMembers(query));
    } catch (error) {
      this.members.set([]);
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar el directorio de miembros en este momento.' }));
    } finally {
      this.isLoading.set(false);
    }
  }
}
