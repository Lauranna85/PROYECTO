import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { MemberProfile } from '../auth/auth.models';
import { AuthStateService } from '../auth/auth-state.service';
import { MemberProfileApiService } from './member-profile-api.service';
import { UpdateMemberProfileRequest } from './member-profile.models';

@Injectable({ providedIn: 'root' })
export class MemberProfileService {
  constructor(
    private readonly memberProfileApi: MemberProfileApiService,
    private readonly authState: AuthStateService
  ) {}

  async loadProfile(): Promise<MemberProfile> {
    const member = await firstValueFrom(this.memberProfileApi.getCurrentMemberProfile());
    this.authState.setMember(member);
    return member;
  }

  async updateProfile(request: UpdateMemberProfileRequest): Promise<MemberProfile> {
    const member = await firstValueFrom(this.memberProfileApi.updateCurrentMemberProfile(request));
    this.authState.setMember(member);
    return member;
  }
}
