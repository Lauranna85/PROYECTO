import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { authTokenInterceptor } from '../auth/auth.interceptor';
import { AuthStateService } from '../auth/auth-state.service';
import { AuthStorageService } from '../auth/auth-storage.service';
import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { FataService } from './fata.service';

describe('FataService', () => {
  let fataService: FataService;
  let authState: AuthStateService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        AuthStorageService,
        AuthStateService,
        FataService,
        provideHttpClient(withInterceptors([authTokenInterceptor])),
        provideHttpClientTesting(),
        {
          provide: APP_ENVIRONMENT,
          useValue: {
            production: false,
            apiBaseUrl: 'http://localhost:8080/api/v1'
          }
        }
      ]
    });

    fataService = TestBed.inject(FataService);
    authState = TestBed.inject(AuthStateService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    try {
      httpTestingController.verify();
    } finally {
      localStorage.clear();
      TestBed.resetTestingModule();
    }
  });

  it('lists public sources without requiring an authorization header', async () => {
    const promise = fataService.listSources();

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/fata/sources');
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush([
      {
        sourceCode: 'FATA_SALA_2025_2026',
        sourceName: 'Sala',
        seasonLabel: '2025-2026',
        competitionType: 'SALA',
        sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
        active: true,
        syncSupported: true,
        latestSyncRunId: 9,
        latestSyncStatus: 'SUCCEEDED',
        latestSyncStartedAt: '2026-07-08T10:00:00',
        latestSyncFinishedAt: '2026-07-08T10:02:00',
        latestSuccessfulSyncFinishedAt: '2026-07-08T10:02:00',
        latestSnapshotFetchedAt: '2026-07-08T10:02:00',
        latestEntryCount: 24,
        latestSyncErrorMessage: null
      }
    ]);

    await expect(promise).resolves.toHaveLength(1);
  });

  it('still works while authenticated and keeps the bearer token available', async () => {
    authState.setTokens({
      accessToken: 'access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });

    const promise = fataService.getLatestRanking('FATA_AIRE_LIBRE_2026');

    const request = httpTestingController.expectOne('http://localhost:8080/api/v1/fata/rankings/FATA_AIRE_LIBRE_2026/latest');
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    request.flush({
      sourceCode: 'FATA_AIRE_LIBRE_2026',
      sourceUrl: 'https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26',
      rankingDate: '2026-07-01',
      fetchedAt: '2026-07-01T10:00:00',
      totalEntries: 1,
      groups: []
    });

    await expect(promise).resolves.toMatchObject({ sourceCode: 'FATA_AIRE_LIBRE_2026', totalEntries: 1 });
  });
});
