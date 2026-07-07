import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { FataLatestRanking, FataSourceSummary } from './fata.models';

@Injectable({ providedIn: 'root' })
export class FataApiService {
  private readonly httpClient = inject(HttpClient);
  private readonly environment = inject(APP_ENVIRONMENT);

  listSources(): Observable<FataSourceSummary[]> {
    return this.httpClient.get<FataSourceSummary[]>(`${this.environment.apiBaseUrl}/fata/sources`);
  }

  getLatestRanking(sourceCode: string): Observable<FataLatestRanking> {
    return this.httpClient.get<FataLatestRanking>(`${this.environment.apiBaseUrl}/fata/rankings/${sourceCode}/latest`);
  }
}
