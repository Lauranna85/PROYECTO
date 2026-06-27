import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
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
export class ChampionshipApiService {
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

    return this.httpClient.get<ChampionshipSummary[]>(`${this.environment.apiBaseUrl}/championships`, { params });
  }

  getChampionship(id: number): Observable<ChampionshipDetail> {
    return this.httpClient.get<ChampionshipDetail>(`${this.environment.apiBaseUrl}/championships/${id}`);
  }

  listResults(filters: ChampionshipResultFilters = {}): Observable<ChampionshipResult[]> {
    let params = new HttpParams();

    if (typeof filters.championshipId === 'number') {
      params = params.set('championshipId', String(filters.championshipId));
    }

    if (typeof filters.memberId === 'number') {
      params = params.set('memberId', String(filters.memberId));
    }

    return this.httpClient.get<ChampionshipResult[]>(`${this.environment.apiBaseUrl}/championships/results`, { params });
  }

  createParticipationNotice(
    championshipId: number,
    request: ChampionshipParticipationNoticeRequest
  ): Observable<ChampionshipParticipationNoticeResponse> {
    return this.httpClient.post<ChampionshipParticipationNoticeResponse>(
      `${this.environment.apiBaseUrl}/championships/${championshipId}/participation-notices`,
      request
    );
  }

  createChampionship(request: CreateChampionshipRequest): Observable<AdminChampionshipResponse> {
    return this.httpClient.post<AdminChampionshipResponse>(`${this.environment.apiBaseUrl}/admin/championships`, request);
  }

  upsertResult(
    championshipId: number,
    memberId: number,
    request: UpsertChampionshipResultRequest
  ): Observable<ChampionshipResult> {
    return this.httpClient.put<ChampionshipResult>(
      `${this.environment.apiBaseUrl}/admin/championships/${championshipId}/results/${memberId}`,
      request
    );
  }
}
