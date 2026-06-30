import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminMembersPageComponent } from './admin-members-page.component';

describe('AdminMembersPageComponent', () => {
  const listMembers = vi.fn();

  beforeEach(() => {
    listMembers.mockImplementation(async (query?: string) => [
      {
        id: 7,
        firstName: query === 'LIC-7' ? 'Lucía' : 'Alice',
        lastName: query === 'LIC-7' ? 'Licencia' : 'Archer',
        email: 'alice@example.com',
        phone: '555-0101',
        birthDate: null,
        dni: '12345678A',
        licenseNumber: 'LIC-7',
        licenseExpiryDate: '2030-06-01',
        accountStatus: 'ACTIVE',
        memberType: 'STUDENT',
        bowType: null,
        bowCategory: null,
        competitionCategory: null,
        roles: ['ROLE_STUDENT']
      }
    ]);
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('waits for an explicit search before loading members', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminMembersPageComponent],
      providers: [
        {
          provide: AdminService,
          useValue: { listMembers }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminMembersPageComponent);
    fixture.detectChanges();

    expect(listMembers).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Usá el buscador para localizar miembros concretos');
  });

  it('submits the query to the backend and renders matching members', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminMembersPageComponent],
      providers: [
        {
          provide: AdminService,
          useValue: { listMembers }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminMembersPageComponent);
    fixture.detectChanges();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('LIC-7');
    fixture.detectChanges();

    fixture.debugElement.query(By.css('form')).triggerEventHandler('ngSubmit');
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listMembers).toHaveBeenCalledWith('LIC-7');
    expect(fixture.nativeElement.textContent).toContain('Lucía Licencia');
    expect(fixture.nativeElement.textContent).toContain('Consulta aplicada');
  });
});
