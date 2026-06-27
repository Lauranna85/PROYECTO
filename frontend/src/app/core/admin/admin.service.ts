import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { AdminApiService } from './admin-api.service';
import { MemberRequestDecisionResponse, PendingMemberRequest } from './admin.models';

@Injectable({ providedIn: 'root' })
export class AdminService {
  constructor(private readonly adminApi: AdminApiService) {}

  listPendingMemberRequests(): Promise<PendingMemberRequest[]> {
    return firstValueFrom(this.adminApi.listPendingMemberRequests());
  }

  approveMemberRequest(memberId: number): Promise<MemberRequestDecisionResponse> {
    return firstValueFrom(this.adminApi.approveMemberRequest(memberId));
  }

  rejectMemberRequest(memberId: number): Promise<MemberRequestDecisionResponse> {
    return firstValueFrom(this.adminApi.rejectMemberRequest(memberId));
  }
}
