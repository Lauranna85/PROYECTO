import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { PalmaresApiService } from './palmares-api.service';
import {
  ChampionshipDetail,
  ChampionshipListFilters,
  PalmaresParticipationNoticeRequest,
  PalmaresParticipationNoticeResponse,
  ChampionshipResult,
  ChampionshipResultFilters,
  ChampionshipSummary
} from './palmares.models';

@Injectable({ providedIn: 'root' })
export class PalmaresService {
  constructor(private readonly championshipApi: PalmaresApiService) {}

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
    request: PalmaresParticipationNoticeRequest
  ): Promise<PalmaresParticipationNoticeResponse> {
    return firstValueFrom(this.championshipApi.createParticipationNotice(championshipId, request));
  }
}
