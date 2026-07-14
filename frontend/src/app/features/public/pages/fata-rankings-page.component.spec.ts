import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { FataService } from '../../../core/fata/fata.service';
import { FataRankingsPageComponent } from './fata-rankings-page.component';

describe('FataRankingsPageComponent', () => {
  const listSources = vi.fn();
  const getLatestRanking = vi.fn();

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('renders public source selection and latest ranking data', async () => {
    listSources.mockResolvedValue([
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
        latestSyncStartedAt: '2026-07-02T12:00:00',
        latestSyncFinishedAt: '2026-07-02T12:05:00',
        latestSuccessfulSyncFinishedAt: '2026-07-02T12:05:00',
        latestSnapshotFetchedAt: '2026-07-02T12:05:00',
        latestEntryCount: 2,
        latestSyncErrorMessage: null
      }
    ]);
    getLatestRanking.mockResolvedValue({
      sourceCode: 'FATA_SALA_2025_2026',
      sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
      rankingDate: '2026-07-02',
      fetchedAt: '2026-07-02T12:05:00',
      totalEntries: 2,
      groups: [
        {
          category: 'COMPUESTO ABSOLUTO HOMBRE',
          bowType: 'COMPUESTO',
          competitionCategory: 'CM',
          entries: [
            {
              rankingPosition: 1,
              athleteName: 'Agustín Rodríguez',
              clubName: 'Club Asirio',
              points: 1716
            }
          ]
        }
      ]
    });

    await configureTestingModule(false);

    const fixture = TestBed.createComponent(FataRankingsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;

    expect(listSources).toHaveBeenCalled();
    expect(getLatestRanking).toHaveBeenCalledWith('FATA_SALA_2025_2026');
    expect(text).toContain('Clasificaciones FATA');
    expect(text).toContain('Sala 2025-2026');
    expect(text).toContain('Agustín Rodríguez');
    expect(text).toContain('Club Asirio');
    expect(text).toContain('Última sincronización válida');
  });

  it('shows an empty-state message when the selected source has no synchronized ranking yet', async () => {
    listSources.mockResolvedValue([
      {
        sourceCode: 'FATA_AIRE_LIBRE_2024_2025',
        sourceName: 'Aire libre',
        seasonLabel: '2024-2025',
        competitionType: 'AIRE_LIBRE',
        sourceUrl: 'https://resultados.fatarco.es/2025/ranking.php',
        active: true,
        syncSupported: true,
        latestSyncRunId: null,
        latestSyncStatus: null,
        latestSyncStartedAt: null,
        latestSyncFinishedAt: null,
        latestSuccessfulSyncFinishedAt: null,
        latestSnapshotFetchedAt: null,
        latestEntryCount: null,
        latestSyncErrorMessage: null
      }
    ]);
    getLatestRanking.mockRejectedValue(
      new HttpErrorResponse({
        status: 404,
         error: { message: 'Todavía no hay una clasificación sincronizada para esta fuente.' }
      })
    );

    await configureTestingModule(true);

    const fixture = TestBed.createComponent(FataRankingsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Todavía no hay una clasificación disponible para la fuente seleccionada.');
    expect(fixture.nativeElement.textContent).toContain('durante tu sesión');
  });

  it('renders admin-created active sources coherently in the public listing', async () => {
    listSources.mockResolvedValue([
      {
        sourceCode: 'FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA',
        sourceName: 'Liga andaluza',
        seasonLabel: '2027',
        competitionType: 'AIRE_LIBRE',
        sourceUrl: 'https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27',
        active: true,
        syncSupported: true,
        latestSyncRunId: 12,
        latestSyncStatus: 'SUCCEEDED',
        latestSyncStartedAt: '2026-07-08T09:00:00',
        latestSyncFinishedAt: '2026-07-08T09:02:00',
        latestSuccessfulSyncFinishedAt: '2026-07-08T09:02:00',
        latestSnapshotFetchedAt: '2026-07-08T09:02:00',
        latestEntryCount: 14,
        latestSyncErrorMessage: null
      },
      {
        sourceCode: 'FATA_SALA_2025_2026',
        sourceName: 'Sala',
        seasonLabel: '2025-2026',
        competitionType: 'SALA',
        sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
        active: true,
        syncSupported: true,
        latestSyncRunId: null,
        latestSyncStatus: null,
        latestSyncStartedAt: null,
        latestSyncFinishedAt: null,
        latestSuccessfulSyncFinishedAt: null,
        latestSnapshotFetchedAt: null,
        latestEntryCount: null,
        latestSyncErrorMessage: null
      }
    ]);
    getLatestRanking.mockResolvedValue({
      sourceCode: 'FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA',
      sourceUrl: 'https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27',
      rankingDate: '2026-07-08',
      fetchedAt: '2026-07-08T09:02:00',
      totalEntries: 14,
      groups: []
    });

    await configureTestingModule(false);

    const fixture = TestBed.createComponent(FataRankingsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(getLatestRanking).toHaveBeenCalledWith('FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA');
    expect(fixture.nativeElement.textContent).toContain('Liga andaluza 2027');
    expect(fixture.nativeElement.textContent).toContain('Entradas');
    expect(fixture.nativeElement.textContent).toContain('14');
    expect(fixture.nativeElement.textContent).toContain('Última sincronización válida');
  });

  async function configureTestingModule(isAuthenticated: boolean): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [FataRankingsPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: FataService,
          useValue: {
            listSources,
            getLatestRanking
          }
        },
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => isAuthenticated,
            member: () =>
              isAuthenticated
                ? {
                    id: 7,
                    firstName: 'Alex',
                    lastName: 'Member',
                    email: 'member@example.com',
                    roles: ['ROLE_STUDENT']
                  }
                : null
          }
        }
      ]
    }).compileComponents();
  }
});
