import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { FataApiService } from './fata-api.service';
import { FataLatestRanking, FataSourceSummary } from './fata.models';

@Injectable({ providedIn: 'root' })
export class FataService {
  constructor(private readonly fataApi: FataApiService) {}

  listSources(): Promise<FataSourceSummary[]> {
    return firstValueFrom(this.fataApi.listSources());
  }

  getLatestRanking(sourceCode: string): Promise<FataLatestRanking> {
    return firstValueFrom(this.fataApi.getLatestRanking(sourceCode));
  }
}
