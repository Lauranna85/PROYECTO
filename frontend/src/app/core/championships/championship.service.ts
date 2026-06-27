import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { ChampionshipApiService } from './championship-api.service';
import {
  AdminChampionshipResponse,
  ChampionshipDetail,
  ChampionshipListFilters,
  ChampionshipParticipationNoticeRequest,
  ChampionshipParticipationNoticeResponse,
  ChampionshipResult,
  ChampionshipResultFilters,
  ChampionshipSummary,
  CreateChampionshipRequest,
  UpsertChampionshipResultRequest
} from './championship.models';

@Injectable({ providedIn: 'root' })
export class ChampionshipService {
  constructor(private readonly championshipApi: ChampionshipApiService) {}

  listChampionships(filters: ChampionshipListFilters = {}): Promise<ChampionshipSummary[]> {
    return firstValueFrom(this.championshipApi.listChampionships(filters));
  }

  getChampionship(id: number): Promise<ChampionshipDetail> {
    return firstValueFrom(this.championshipApi.getChampionship(id));
  }

  listResults(filters: ChampionshipResultFilters = {}): Promise<ChampionshipResult[]> {
    return firstValueFrom(this.championshipApi.listResults(filters));
  }

  createParticipationNotice(
    championshipId: number,
    request: ChampionshipParticipationNoticeRequest
  ): Promise<ChampionshipParticipationNoticeResponse> {
    return firstValueFrom(this.championshipApi.createParticipationNotice(championshipId, request));
  }

  createChampionship(request: CreateChampionshipRequest): Promise<AdminChampionshipResponse> {
    return firstValueFrom(this.championshipApi.createChampionship(request));
  }

  upsertResult(championshipId: number, memberId: number, request: UpsertChampionshipResultRequest): Promise<ChampionshipResult> {
    return firstValueFrom(this.championshipApi.upsertResult(championshipId, memberId, request));
  }
}
