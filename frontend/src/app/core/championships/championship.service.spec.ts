import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { authTokenInterceptor } from '../auth/auth.interceptor';
import { AuthStateService } from '../auth/auth-state.service';
import { AuthStorageService } from '../auth/auth-storage.service';
import { APP_ENVIRONMENT } from '../config/app-environment.token';
import { ChampionshipService } from './championship.service';

describe('ChampionshipService', () => {
  let championshipService: ChampionshipService;
  let authState: AuthStateService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        AuthStorageService,
        AuthStateService,
        ChampionshipService,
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

    championshipService = TestBed.inject(ChampionshipService);
    authState = TestBed.inject(AuthStateService);
    httpTestingController = TestBed.inject(HttpTestingController);

    authState.setTokens({
      accessToken: 'access-token',
      refreshToken: 'refresh-token',
      tokenType: 'Bearer',
      expiresIn: 900,
      accountStatus: 'ACTIVE'
    });
  });

  afterEach(() => {
    try {
      httpTestingController.verify();
    } finally {
      localStorage.clear();
      TestBed.resetTestingModule();
    }
  });

  it('lists championships for authenticated users', async () => {
    const promise = championshipService.listChampionships({ q: 'open', active: true });

    const request = httpTestingController.expectOne(
      'http://localhost:8080/api/v1/championships?q=open&active=true'
    );
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('Authorization')).toBe('Bearer access-token');
    request.flush([{ id: 10, name: 'Club Open', active: true }]);

    await expect(promise).resolves.toHaveLength(1);
  });

  it('loads detail and results snapshots', async () => {
    const detailPromise = championshipService.getChampionship(9);
    const detailRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/championships/9');
    expect(detailRequest.request.method).toBe('GET');
    detailRequest.flush({ id: 9, name: 'Indoor Open', active: true });
    await expect(detailPromise).resolves.toMatchObject({ id: 9, name: 'Indoor Open' });

    const resultsPromise = championshipService.listResults({ championshipId: 9, memberId: 7 });
    const resultsRequest = httpTestingController.expectOne(
      'http://localhost:8080/api/v1/championships/results?championshipId=9&memberId=7'
    );
    expect(resultsRequest.request.method).toBe('GET');
    resultsRequest.flush([{ resultId: 21, championshipId: 9, memberId: 7, rankingPosition: 2, score: 590, wonChampionship: false }]);
    await expect(resultsPromise).resolves.toHaveLength(1);
  });

  it('creates participation notices for a selected championship', async () => {
    const promise = championshipService.createParticipationNotice(12, {
      notes: 'Registered externally already.'
    });

    const request = httpTestingController.expectOne(
      'http://localhost:8080/api/v1/championships/12/participation-notices'
    );
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ notes: 'Registered externally already.' });
    request.flush({ noticeId: 31, championshipId: 12, memberId: 7, notes: 'Registered externally already.' });

    await expect(promise).resolves.toMatchObject({ noticeId: 31, championshipId: 12 });
  });

});
