import { Component, OnInit, computed, inject, signal } from '@angular/core';

import { AdminService } from '../../../core/admin/admin.service';
import { MemberRequestDecisionResponse, PendingMemberRequest } from '../../../core/admin/admin.models';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

@Component({
  selector: 'app-member-approvals-page',
  imports: [SectionCardComponent],
  templateUrl: './member-approvals-page.component.html',
  styleUrl: './member-approvals-page.component.scss'
})
export class MemberApprovalsPageComponent implements OnInit {
  private readonly adminService = inject(AdminService);

  protected readonly requests = signal<PendingMemberRequest[]>([]);
  protected readonly latestDecision = signal<MemberRequestDecisionResponse | null>(null);
  protected readonly decisionLog = signal<MemberRequestDecisionResponse[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly busyMemberId = signal<number | null>(null);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;
  protected readonly formatEnum = formatEnum;
  protected readonly totals = computed(() => ({
    pending: this.requests().length,
    approved: this.decisionLog().filter((decision) => decision.accountStatus === 'ACTIVE').length,
    rejected: this.decisionLog().filter((decision) => decision.accountStatus === 'REJECTED').length
  }));

  ngOnInit(): void {
    void this.loadRequests();
  }

  protected async loadRequests(): Promise<void> {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      this.requests.set(await this.adminService.listPendingMemberRequests());
    } catch (error) {
      this.requests.set([]);
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar las solicitudes pendientes de miembros en este momento.' }));
    } finally {
      this.isLoading.set(false);
    }
  }

  protected async approve(memberId: number): Promise<void> {
    await this.runDecision(memberId, () => this.adminService.approveMemberRequest(memberId), 'La solicitud del miembro se aprobó correctamente.');
  }

  protected async reject(memberId: number): Promise<void> {
    await this.runDecision(memberId, () => this.adminService.rejectMemberRequest(memberId), 'La solicitud del miembro se rechazó correctamente.');
  }

  protected isBusy(memberId: number): boolean {
    return this.busyMemberId() === memberId;
  }

  protected latestDecisionDateLabel(decision: MemberRequestDecisionResponse): string {
    return decision.accountStatus === 'REJECTED' ? 'Fecha de rechazo' : 'Fecha de aprobación';
  }

  protected latestDecisionDateFallback(): string {
    return 'Sin fecha informada';
  }

  private async runDecision(
    memberId: number,
    action: () => Promise<MemberRequestDecisionResponse>,
    successMessage: string
  ): Promise<void> {
    this.busyMemberId.set(memberId);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    try {
      const response = await action();
      this.latestDecision.set(response);
      this.decisionLog.update((decisions) => [response, ...decisions]);
      this.successMessage.set(successMessage);
      this.requests.update((requests) => requests.filter((request) => request.id !== memberId));
    } catch (error) {
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede actualizar la solicitud del miembro en este momento.' }));
    } finally {
      this.busyMemberId.set(null);
    }
  }
}
