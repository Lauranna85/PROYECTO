import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { MemberApprovalsPageComponent } from './member-approvals-page.component';

describe('MemberApprovalsPageComponent', () => {
  const listPendingMemberRequests = vi.fn();
  const approveMemberRequest = vi.fn();
  const rejectMemberRequest = vi.fn();

  beforeEach(() => {
    listPendingMemberRequests.mockResolvedValue([
      {
        id: 21,
        firstName: 'Jordan',
        lastName: 'Applicant',
        email: 'jordan@example.com',
        phone: '555-0199',
        dni: '12345678A',
        birthDate: '2000-01-15',
        licenseNumber: null,
        licenseExpiryDate: null,
        memberType: 'STUDENT',
        accountStatus: 'PENDING_APPROVAL',
        roles: ['ROLE_STUDENT'],
        createdAt: '2026-06-25T12:00:00'
      }
    ]);
    approveMemberRequest.mockResolvedValue({
      memberId: 21,
      firstName: 'Jordan',
      lastName: 'Applicant',
      accountStatus: 'ACTIVE',
      memberType: 'STUDENT',
      roles: ['ROLE_STUDENT'],
      approvedAt: '2026-06-25T13:00:00',
      message: 'Member request approved successfully.'
    });
    rejectMemberRequest.mockResolvedValue({
      memberId: 21,
      firstName: 'Jordan',
      lastName: 'Applicant',
      accountStatus: 'REJECTED',
      memberType: 'STUDENT',
      roles: ['ROLE_STUDENT'],
      approvedAt: null,
      message: 'Member request rejected successfully.'
    });
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('renders pending member requests', async () => {
    await configureTestingModule();

    const fixture = TestBed.createComponent(MemberApprovalsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listPendingMemberRequests).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Jordan Applicant');
    expect(fixture.nativeElement.textContent).toContain('Aprobar');
    expect(fixture.nativeElement.textContent).toContain('Pendientes');
    expect(fixture.nativeElement.textContent).toContain('Aprobadas');
    expect(fixture.nativeElement.textContent).toContain('Rechazadas');
  });

  it('removes a request from the list after approval', async () => {
    await configureTestingModule();

    const fixture = TestBed.createComponent(MemberApprovalsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();

    await fixture.componentInstance['approve'](21);
    fixture.detectChanges();

    expect(approveMemberRequest).toHaveBeenCalledWith(21);
    expect(fixture.nativeElement.textContent).toContain('La solicitud del miembro se aprobó correctamente.');
    expect(fixture.componentInstance['requests']()).toHaveLength(0);
    expect(fixture.componentInstance['totals']().approved).toBe(1);
    expect(fixture.componentInstance['totals']().pending).toBe(0);
  });

  it('tracks rejected requests in the session summary', async () => {
    await configureTestingModule();

    const fixture = TestBed.createComponent(MemberApprovalsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();

    await fixture.componentInstance['reject'](21);
    fixture.detectChanges();

    expect(rejectMemberRequest).toHaveBeenCalledWith(21);
    expect(fixture.componentInstance['totals']().rejected).toBe(1);
    expect(fixture.componentInstance['totals']().pending).toBe(0);
    expect(fixture.nativeElement.textContent).toContain('Fecha de rechazo');
    expect(fixture.nativeElement.textContent).toContain('Sin fecha informada');
  });

  it('shows approval wording for approved latest decisions', async () => {
    await configureTestingModule();

    const fixture = TestBed.createComponent(MemberApprovalsPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();

    await fixture.componentInstance['approve'](21);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Fecha de aprobación');
    expect(fixture.nativeElement.textContent).toContain('25 jun 2026, 13:00');
    expect(fixture.nativeElement.textContent).toContain('Jordan Applicant');
  });

  async function configureTestingModule(): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [MemberApprovalsPageComponent],
      providers: [
        {
          provide: AdminService,
          useValue: {
            listPendingMemberRequests,
            approveMemberRequest,
            rejectMemberRequest
          }
        }
      ]
    }).compileComponents();
  }
});
