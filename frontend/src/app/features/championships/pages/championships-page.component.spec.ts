import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { ChampionshipService } from '../../../core/championships/championship.service';
import { ChampionshipsPageComponent } from './championships-page.component';

describe('ChampionshipsPageComponent', () => {
  const listChampionships = vi.fn();
  const getChampionship = vi.fn();
  const listResults = vi.fn();
  const createParticipationNotice = vi.fn();

  beforeEach(() => {
    listChampionships.mockResolvedValue([
      {
        id: 10,
        name: 'Club Open',
        modality: 'TARGET',
        environmentType: 'OUTDOOR',
        location: 'Seville',
        startDate: '2026-07-10',
        endDate: '2026-07-12',
        active: true
      }
    ]);
    getChampionship.mockResolvedValue({
      id: 10,
      name: 'Club Open',
      modality: 'TARGET',
      environmentType: 'OUTDOOR',
      location: 'Seville',
      startDate: '2026-07-10',
      endDate: '2026-07-12',
      sourceType: 'MANUAL',
      externalUrl: 'https://example.com/club-open',
      active: true,
      participationNoticeCount: 2,
      currentMemberHasParticipationNotice: false,
      currentMemberParticipationNoticeId: null
    });
    listResults.mockImplementation(async (filters?: { championshipId?: number; memberId?: number }) => {
      if (filters?.memberId) {
        return [
          {
            resultId: 99,
            championshipId: 10,
            championshipName: 'Club Open',
            memberId: 7,
            memberFullName: 'Alex Member',
            rankingPosition: 2,
            score: 590,
            wonChampionship: false,
            notes: 'Solid finish'
          }
        ];
      }

      return [
        {
          resultId: 55,
          championshipId: 10,
          championshipName: 'Club Open',
          memberId: 8,
          memberFullName: 'Morgan Archer',
          rankingPosition: 1,
          score: 612,
          wonChampionship: true,
          notes: 'Winner'
        }
      ];
    });
    createParticipationNotice.mockResolvedValue({ noticeId: 20, championshipId: 10, updatedAt: '2026-07-01T10:00:00' });
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('shows an admin handoff instead of inline admin management', async () => {
    await configureTestingModule(['ROLE_ADMIN']);

    const fixture = TestBed.createComponent(ChampionshipsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listChampionships).toHaveBeenCalled();
    expect(getChampionship).toHaveBeenCalledWith(10);
    expect(listResults).toHaveBeenCalledWith({ memberId: 7 });
    expect(fixture.nativeElement.textContent).toContain('Derivación administrativa');
    expect(fixture.nativeElement.textContent).toContain('área administrativa de campeonatos');
    expect(fixture.nativeElement.textContent).not.toContain('Create championship');
    expect(fixture.nativeElement.textContent).not.toContain('Upsert result');
  });

  it('keeps the member participation flow visible for student roles', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ChampionshipsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    await fixture.componentInstance['selectChampionship'](10);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Enviar aviso de participación');
    expect(fixture.nativeElement.textContent).not.toContain('Derivación administrativa');
    expect(fixture.nativeElement.textContent).not.toContain('Create championship');
    expect(fixture.nativeElement.textContent).not.toContain('Upsert result');
  });

  it('renders championships and published result snapshots from the backend', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ChampionshipsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    await fixture.componentInstance['selectChampionship'](10);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Club Open');
    expect(fixture.nativeElement.textContent).toContain('Morgan Archer');
    expect(fixture.nativeElement.textContent).toContain('Puntuación590');
  });

  async function configureTestingModule(roles: string[]): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [ChampionshipsPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: ChampionshipService,
          useValue: {
            listChampionships,
            getChampionship,
            listResults,
            createParticipationNotice
          }
        },
        {
          provide: AuthStateService,
          useValue: {
            member: () => ({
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
            })
          }
        }
      ]
    }).compileComponents();
  }
});
