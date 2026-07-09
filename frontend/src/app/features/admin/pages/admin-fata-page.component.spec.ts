import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { FataService } from '../../../core/fata/fata.service';
import { AdminFataPageComponent } from './admin-fata-page.component';

describe('AdminFataPageComponent', () => {
  const syncFataSource = vi.fn();
  const listSources = vi.fn();

  beforeEach(() => {
    syncFataSource.mockResolvedValue({ entriesImported: 24 });
    listSources.mockResolvedValue([
      {
        sourceCode: 'FATA_SALA_2025_2026',
        sourceUrl: 'https://resultados.fatarco.es/2026/raus.php',
        active: true,
        syncSupported: true,
        latestSyncStatus: 'SUCCEEDED',
        latestSyncStartedAt: '2026-07-08T10:00:00',
        latestSyncFinishedAt: '2026-07-08T10:02:00',
        latestEntryCount: 24
      }
    ]);
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('renders FATA sync controls on the dedicated admin route page', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminFataPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            syncFataSource
          }
        },
        {
          provide: FataService,
          useValue: {
            listSources
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminFataPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Sincronización FATA');
    expect(fixture.nativeElement.textContent).toContain('Fuentes FATA');
    expect(fixture.nativeElement.textContent).toContain('Sincronizar ahora');
    expect(fixture.nativeElement.textContent).toContain('Actualizar fuentes');
  });

  it('keeps manual sync working from the dedicated FATA page', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminFataPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: {
            syncFataSource
          }
        },
        {
          provide: FataService,
          useValue: {
            listSources
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminFataPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const button = fixture.nativeElement.querySelector('.sync-card__action') as HTMLButtonElement | null;

    button?.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(syncFataSource).toHaveBeenCalledWith('FATA_SALA_2025_2026');
    expect(fixture.nativeElement.textContent).toContain('Sincronización completada');
  });
});
