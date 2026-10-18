import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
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
export class PalmaresApiService {
  private readonly httpClient = inject(HttpClient);
  private readonly environment = inject(APP_ENVIRONMENT);

  listChampionships(filters: ChampionshipListFilters = {}): Observable<ChampionshipSummary[]> {
    let params = new HttpParams();

    if (filters.q?.trim()) {
      params = params.set('q', filters.q.trim());
    }

    if (typeof filters.active === 'boolean') {
      params = params.set('active', String(filters.active));
    }

    return this.httpClient.get<ChampionshipSummary[]>(`${this.environment.apiBaseUrl}/palmares`, { params });
  }

  getChampionship(id: number): Observable<ChampionshipDetail> {
    return this.httpClient.get<ChampionshipDetail>(`${this.environment.apiBaseUrl}/palmares/${id}`);
  }

  listResults(filters: ChampionshipResultFilters = {}): Observable<ChampionshipResult[]> {
    let params = new HttpParams();

    if (typeof filters.championshipId === 'number') {
      params = params.set('championshipId', String(filters.championshipId));
    }

    if (typeof filters.memberId === 'number') {
      params = params.set('memberId', String(filters.memberId));
    }

    return this.httpClient.get<ChampionshipResult[]>(`${this.environment.apiBaseUrl}/palmares/results`, { params });
  }

  createParticipationNotice(
    championshipId: number,
    request: PalmaresParticipationNoticeRequest
  ): Observable<PalmaresParticipationNoticeResponse> {
    return this.httpClient.post<PalmaresParticipationNoticeResponse>(
      `${this.environment.apiBaseUrl}/palmares/${championshipId}/participation-notices`,
      request
    );
  }
}
