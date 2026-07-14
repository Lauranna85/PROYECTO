import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminFataPageComponent } from './admin-fata-page.component';

describe('AdminFataPageComponent', () => {
  const syncFataSource = vi.fn();
  const listFataSources = vi.fn();
  const createFataSource = vi.fn();
  const updateFataSourceActivation = vi.fn();

  beforeEach(() => {
    syncFataSource.mockResolvedValue({ entriesImported: 24 });
    createFataSource.mockResolvedValue({
      sourceCode: 'FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA',
      sourceName: 'Liga andaluza',
      seasonLabel: '2027',
      competitionType: 'AIRE_LIBRE'
    });
    updateFataSourceActivation.mockResolvedValue({
      sourceCode: 'FATA_SALA_2025_2026',
      sourceName: 'Sala',
      seasonLabel: '2025-2026',
      competitionType: 'SALA',
      active: false
    });
    listFataSources.mockResolvedValue([
      {
        sourceCode: 'FATA_SALA_2025_2026',
        sourceName: 'Sala',
        seasonLabel: '2025-2026',
        competitionType: 'SALA',
        sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
        active: true,
        syncSupported: true,
        latestSyncRunId: 9,
        latestSyncStatus: 'FAILED',
        latestSyncStartedAt: '2026-07-08T10:00:00',
        latestSyncFinishedAt: '2026-07-08T10:02:00',
        latestSuccessfulSyncFinishedAt: '2026-07-07T08:00:00',
        latestSnapshotFetchedAt: '2026-07-07T08:00:00',
        latestEntryCount: 24,
        latestSyncErrorMessage: 'FATA site unavailable',
        recentRuns: [
          {
            syncRunId: 9,
            status: 'FAILED',
            startedAt: '2026-07-08T10:00:00',
            finishedAt: '2026-07-08T10:02:00',
            entriesImported: null,
            errorMessage: 'FATA site unavailable'
          }
        ]
      }
    ]);
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('renders FATA operational controls on the admin page', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminFataPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            syncFataSource,
            listFataSources,
            createFataSource,
            updateFataSourceActivation
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminFataPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Sincronización FATA');
    expect(fixture.nativeElement.textContent).toContain('Nueva fuente FATA');
    expect(fixture.nativeElement.textContent).toContain('Historial reciente');
    expect(fixture.nativeElement.textContent).toContain('FATA site unavailable');
  });

  it('keeps manual sync working from the dedicated FATA page', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminFataPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            syncFataSource,
            listFataSources,
            createFataSource,
            updateFataSourceActivation
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminFataPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const button = fixture.nativeElement.querySelector('.sync-card__actions .secondary-button') as HTMLButtonElement | null;

    button?.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(syncFataSource).toHaveBeenCalledWith('FATA_SALA_2025_2026');
    expect(fixture.nativeElement.textContent).toContain('Sincronización completada');
  });

  it('submits new administrative FATA sources', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminFataPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            syncFataSource,
            listFataSources,
            createFataSource,
            updateFataSourceActivation
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminFataPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const inputs = fixture.nativeElement.querySelectorAll('input');
    inputs[1].value = '2027';
    inputs[1].dispatchEvent(new Event('input'));
    inputs[2].value = 'https://resultados.fatarco.es/2027/resultados.php';
    inputs[2].dispatchEvent(new Event('input'));
    fixture.nativeElement.querySelector('form')?.dispatchEvent(new Event('submit'));

    await fixture.whenStable();
    fixture.detectChanges();

    expect(createFataSource).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Fuente creada');
  });

  it('reloads the administrative source lifecycle after create and activation changes', async () => {
    listFataSources.mockReset();
    createFataSource.mockReset();
    updateFataSourceActivation.mockReset();

    listFataSources
      .mockResolvedValueOnce([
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
          latestSyncErrorMessage: null,
          recentRuns: []
        }
      ])
      .mockResolvedValueOnce([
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
          latestSyncErrorMessage: null,
          recentRuns: []
        },
        {
          sourceCode: 'FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA',
          sourceName: 'Liga andaluza',
          seasonLabel: '2027',
          competitionType: 'AIRE_LIBRE',
          sourceUrl: 'https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27',
          active: true,
          syncSupported: true,
          latestSyncRunId: null,
          latestSyncStatus: null,
          latestSyncStartedAt: null,
          latestSyncFinishedAt: null,
          latestSuccessfulSyncFinishedAt: null,
          latestSnapshotFetchedAt: null,
          latestEntryCount: null,
          latestSyncErrorMessage: null,
          recentRuns: []
        }
      ])
      .mockResolvedValueOnce([
        {
          sourceCode: 'FATA_SALA_2025_2026',
          sourceName: 'Sala',
          seasonLabel: '2025-2026',
          competitionType: 'SALA',
          sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
          active: false,
          syncSupported: true,
          latestSyncRunId: null,
          latestSyncStatus: null,
          latestSyncStartedAt: null,
          latestSyncFinishedAt: null,
          latestSuccessfulSyncFinishedAt: null,
          latestSnapshotFetchedAt: null,
          latestEntryCount: null,
          latestSyncErrorMessage: null,
          recentRuns: []
        },
        {
          sourceCode: 'FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA',
          sourceName: 'Liga andaluza',
          seasonLabel: '2027',
          competitionType: 'AIRE_LIBRE',
          sourceUrl: 'https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27',
          active: true,
          syncSupported: true,
          latestSyncRunId: null,
          latestSyncStatus: null,
          latestSyncStartedAt: null,
          latestSyncFinishedAt: null,
          latestSuccessfulSyncFinishedAt: null,
          latestSnapshotFetchedAt: null,
          latestEntryCount: null,
          latestSyncErrorMessage: null,
          recentRuns: []
        }
      ]);

    createFataSource.mockResolvedValue({
      sourceCode: 'FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA',
      sourceName: 'Liga andaluza',
      seasonLabel: '2027',
      competitionType: 'AIRE_LIBRE',
      sourceUrl: 'https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27',
      active: true,
      syncSupported: true,
      latestSyncRunId: null,
      latestSyncStatus: null,
      latestSyncStartedAt: null,
      latestSyncFinishedAt: null,
      latestSuccessfulSyncFinishedAt: null,
      latestSnapshotFetchedAt: null,
      latestEntryCount: null,
      latestSyncErrorMessage: null,
      recentRuns: []
    });
    updateFataSourceActivation.mockResolvedValue({
      sourceCode: 'FATA_SALA_2025_2026',
      sourceName: 'Sala',
      seasonLabel: '2025-2026',
      competitionType: 'SALA',
      sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
      active: false,
      syncSupported: true,
      latestSyncRunId: null,
      latestSyncStatus: null,
      latestSyncStartedAt: null,
      latestSyncFinishedAt: null,
      latestSuccessfulSyncFinishedAt: null,
      latestSnapshotFetchedAt: null,
      latestEntryCount: null,
      latestSyncErrorMessage: null,
      recentRuns: []
    });

    await TestBed.configureTestingModule({
      imports: [AdminFataPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            syncFataSource,
            listFataSources,
            createFataSource,
            updateFataSourceActivation
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminFataPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const inputs = fixture.nativeElement.querySelectorAll('input');
    inputs[1].value = '2027';
    inputs[1].dispatchEvent(new Event('input'));
    inputs[2].value = 'https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27';
    inputs[2].dispatchEvent(new Event('input'));
    fixture.nativeElement.querySelector('form')?.dispatchEvent(new Event('submit'));

    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Liga andaluza 2027');
    expect(fixture.nativeElement.textContent).toContain('Fuente creada: Liga andaluza 2027.');

    const actionButtons = Array.from(
      fixture.nativeElement.querySelectorAll('.sync-card__actions .secondary-button') as NodeListOf<HTMLButtonElement>
    );
    const deactivateButton = actionButtons.find((button: HTMLButtonElement) => button.textContent?.includes('Desactivar'));

    deactivateButton?.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(updateFataSourceActivation).toHaveBeenCalledWith('FATA_SALA_2025_2026', false);
    expect(fixture.nativeElement.textContent).toContain('Sala 2025-2026 ahora está inactiva.');
    expect(fixture.nativeElement.textContent).toContain('Activa');
    expect(fixture.nativeElement.textContent).toContain('Inactiva');
  });
});
