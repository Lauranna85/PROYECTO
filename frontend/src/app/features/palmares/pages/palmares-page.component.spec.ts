import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { FataService } from '../../../core/fata/fata.service';
import { MemberPalmaresPageComponent } from './palmares-page.component';

describe('MemberPalmaresPageComponent', () => {
  const listSources = vi.fn();
  const getLatestRanking = vi.fn();

  beforeEach(() => {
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
      totalEntries: 4,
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
            },
            {
              rankingPosition: 2,
              athleteName: 'Carlos López',
              clubName: 'Club Flechas',
              points: 1690
            },
            {
              rankingPosition: 3,
              athleteName: 'Diego Martín',
              clubName: 'Club Diana',
              points: 1675
            },
            {
              rankingPosition: 4,
              athleteName: 'Enzo Navarro',
              clubName: 'Club Asirio',
              points: 1660
            }
          ]
        }
      ]
    });
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('keeps palmares focused on member consultation even for admin roles', async () => {
    await configureTestingModule(['ROLE_ADMIN']);

    const fixture = TestBed.createComponent(MemberPalmaresPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listSources).toHaveBeenCalled();
    expect(getLatestRanking).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Clasificaciones de la FATA');
    expect(fixture.nativeElement.textContent).toContain('Fuente disponible');
    expect(fixture.nativeElement.textContent).not.toContain('Buscar deportista');
    expect(fixture.nativeElement.textContent).not.toContain('Listado del palmarés');
    expect(fixture.nativeElement.textContent).not.toContain('Entrada seleccionada del palmarés');
    expect(fixture.nativeElement.textContent).not.toContain('Seguimiento para socios');
    expect(fixture.nativeElement.textContent).not.toContain('Acceso de socios');
  });

  it('keeps the authenticated ranking view free of extra palmares panels', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(MemberPalmaresPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    await fixture.componentInstance['handleFataSourceSelection']('FATA_SALA_2025_2026');
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).not.toContain('Listado del palmarés');
    expect(fixture.nativeElement.textContent).not.toContain('Entrada seleccionada del palmarés');
    expect(fixture.nativeElement.textContent).not.toContain('Mis resultados publicados');
  });

  it('loads the default top three after selecting a source and then filters by athlete name', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(MemberPalmaresPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(getLatestRanking).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).not.toContain('Buscar deportista');

    await fixture.componentInstance['handleFataSourceSelection']('FATA_SALA_2025_2026');
    await fixture.whenStable();
    fixture.detectChanges();

    expect(getLatestRanking).toHaveBeenCalledWith('FATA_SALA_2025_2026');
    expect(fixture.nativeElement.textContent).toContain('Mostrando los tres primeros puestos de cada categoría');
    expect(fixture.nativeElement.textContent).toContain('Agustín Rodríguez');
    expect(fixture.nativeElement.textContent).toContain('Carlos López');
    expect(fixture.nativeElement.textContent).toContain('Diego Martín');
    expect(fixture.nativeElement.textContent).not.toContain('Enzo Navarro');

    fixture.componentInstance['fataRankingFilterForm'].controls.athleteQuery.setValue('Enzo');
    await fixture.componentInstance['searchFataRanking']();
    fixture.detectChanges();

    expect(getLatestRanking).toHaveBeenCalledTimes(1);
    expect(fixture.nativeElement.textContent).toContain('Enzo Navarro');
    expect(fixture.nativeElement.textContent).toContain('Clasificación cargada');
    expect(fixture.nativeElement.textContent).toContain('Mostrando coincidencias para Enzo');
  });

  it('keeps ranking results visible when opening the full FATA ranking', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(MemberPalmaresPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    await fixture.componentInstance['handleFataSourceSelection']('FATA_SALA_2025_2026');
    await fixture.componentInstance['showFullFataRanking']();
    fixture.detectChanges();

    expect(getLatestRanking).toHaveBeenCalledWith('FATA_SALA_2025_2026');
    expect(fixture.nativeElement.textContent).toContain('COMPUESTO ABSOLUTO HOMBRE');
    expect(fixture.nativeElement.textContent).toContain('Agustín Rodríguez');
    expect(fixture.nativeElement.textContent).toContain('Enzo Navarro');
    expect(fixture.nativeElement.textContent).toContain('Club Asirio');
  });

  async function configureTestingModule(roles: string[], isAuthenticated = true): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [MemberPalmaresPageComponent],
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
                    phone: '555-0100',
                    birthDate: null,
                    dni: '12345678A',
                    licenseNumber: null,
                    licenseExpiryDate: null,
                    accountStatus: 'ACTIVE',
                    memberType: 'STUDENT',
                    bowType: 'RECURVE',
                    bowCategory: 'OLYMPIC',
                    competitionCategory: null,
                    roles
                  }
                : null
          }
        }
      ]
    }).compileComponents();
  }
});
