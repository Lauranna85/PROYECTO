import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { AdminApiService } from './admin-api.service';
import { AdminMemberSummary, AdminReservationSummary, MemberRequestDecisionResponse, PendingMemberRequest } from './admin.models';

@Injectable({ providedIn: 'root' })
export class AdminService {
  constructor(private readonly adminApi: AdminApiService) {}

  listPendingMemberRequests(): Promise<PendingMemberRequest[]> {
    return firstValueFrom(this.adminApi.listPendingMemberRequests());
  }

  listMembers(query?: string): Promise<AdminMemberSummary[]> {
    return firstValueFrom(this.adminApi.listMembers(query));
  }

  listReservations(): Promise<AdminReservationSummary[]> {
    return firstValueFrom(this.adminApi.listReservations());
  }

  approveMemberRequest(memberId: number): Promise<MemberRequestDecisionResponse> {
    return firstValueFrom(this.adminApi.approveMemberRequest(memberId));
  }

  rejectMemberRequest(memberId: number): Promise<MemberRequestDecisionResponse> {
    return firstValueFrom(this.adminApi.rejectMemberRequest(memberId));
  }
}
