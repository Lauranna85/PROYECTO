import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { AdminApiService } from './admin-api.service';
import {
  AdminCreateFataSourceRequest,
  AdminFataSourceSummary,
  AdminFataSyncResponse,
  AdminTrainingClassDeletionResponse,
  AdminTrainingClassSummary,
  AdminMemberActionResponse,
  AdminMemberDirectorySummary,
  AdminMemberDirectoryPage,
  AdminMemberSummary,
  AdminUpdateMemberRequest,
  AdminReservationSummary,
  MemberRequestDecisionResponse,
  PendingMemberRequest
} from './admin.models';

@Injectable({ providedIn: 'root' })
export class AdminService {
  constructor(private readonly adminApi: AdminApiService) {}

  listPendingMemberRequests(): Promise<PendingMemberRequest[]> {
    return firstValueFrom(this.adminApi.listPendingMemberRequests());
  }

  listMembers(query?: string, page = 0): Promise<AdminMemberDirectoryPage> {
    return firstValueFrom(this.adminApi.listMembers(query, page));
  }

  updateMember(memberId: number, request: AdminUpdateMemberRequest): Promise<AdminMemberSummary> {
    return firstValueFrom(this.adminApi.updateMember(memberId, request));
  }

  disableMember(memberId: number): Promise<AdminMemberActionResponse> {
    return firstValueFrom(this.adminApi.disableMember(memberId));
  }

  getMemberDirectorySummary(): Promise<AdminMemberDirectorySummary> {
    return firstValueFrom(this.adminApi.getMemberDirectorySummary());
  }

  listReservations(): Promise<AdminReservationSummary[]> {
    return firstValueFrom(this.adminApi.listReservations());
  }

  listTrainingClasses(date: string): Promise<AdminTrainingClassSummary[]> {
    return firstValueFrom(this.adminApi.listTrainingClasses(date));
  }

  deleteTrainingClass(classId: number): Promise<AdminTrainingClassDeletionResponse> {
    return firstValueFrom(this.adminApi.deleteTrainingClass(classId));
  }

  approveMemberRequest(memberId: number): Promise<MemberRequestDecisionResponse> {
    return firstValueFrom(this.adminApi.approveMemberRequest(memberId));
  }

  rejectMemberRequest(memberId: number): Promise<MemberRequestDecisionResponse> {
    return firstValueFrom(this.adminApi.rejectMemberRequest(memberId));
  }

  syncFataSource(sourceCode: string): Promise<AdminFataSyncResponse> {
    return firstValueFrom(this.adminApi.syncFataSource(sourceCode));
  }

  listFataSources(): Promise<AdminFataSourceSummary[]> {
    return firstValueFrom(this.adminApi.listFataSources());
  }

  createFataSource(request: AdminCreateFataSourceRequest): Promise<AdminFataSourceSummary> {
    return firstValueFrom(this.adminApi.createFataSource(request));
  }

  updateFataSourceActivation(sourceCode: string, active: boolean): Promise<AdminFataSourceSummary> {
    return firstValueFrom(this.adminApi.updateFataSourceActivation(sourceCode, active));
  }
}
