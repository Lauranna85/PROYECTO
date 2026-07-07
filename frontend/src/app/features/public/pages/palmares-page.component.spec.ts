import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { FataService } from '../../../core/fata/fata.service';
import { PalmaresPageComponent } from './palmares-page.component';

describe('PalmaresPageComponent', () => {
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
        sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
        active: true,
        syncSupported: true,
        latestSyncStatus: 'SUCCEEDED',
        latestSyncStartedAt: '2026-07-02T12:00:00',
        latestSyncFinishedAt: '2026-07-02T12:05:00',
        latestEntryCount: 2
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

    const fixture = TestBed.createComponent(PalmaresPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;

    expect(listSources).toHaveBeenCalled();
    expect(getLatestRanking).toHaveBeenCalledWith('FATA_SALA_2025_2026');
    expect(text).toContain('Palmarés');
    expect(text).toContain('Sala 2025-2026');
    expect(text).toContain('Agustín Rodríguez');
    expect(text).toContain('Club Asirio');
  });

  it('shows an empty-state message when the selected source has no synchronized ranking yet', async () => {
    listSources.mockResolvedValue([
      {
        sourceCode: 'FATA_AIRE_LIBRE_2024_2025',
        sourceUrl: 'https://resultados.fatarco.es/2025/ranking.php',
        active: true,
        syncSupported: true,
        latestSyncStatus: null,
        latestSyncStartedAt: null,
        latestSyncFinishedAt: null,
        latestEntryCount: null
      }
    ]);
    getLatestRanking.mockRejectedValue(
      new HttpErrorResponse({
        status: 404,
        error: { message: 'Todavía no hay un palmarés sincronizado para esta fuente.' }
      })
    );

    await configureTestingModule(true);

    const fixture = TestBed.createComponent(PalmaresPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Todavía no hay un palmarés disponible para la fuente seleccionada.');
    expect(fixture.nativeElement.textContent).toContain('durante tu sesión');
  });

  async function configureTestingModule(isAuthenticated: boolean): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [PalmaresPageComponent],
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
