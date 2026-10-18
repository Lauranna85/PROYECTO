import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { toIsoDate } from '../../../shared/utils/page-helpers';
import { AdminTrainingPageComponent } from './admin-training-page.component';

describe('AdminTrainingPageComponent', () => {
  const listTrainingClasses = vi.fn();
  const deleteTrainingClass = vi.fn();
  const today = toIsoDate(new Date());

  beforeEach(() => {
    listTrainingClasses.mockResolvedValue([
      {
        id: 41,
        classDate: today,
        timeSlot: 'MORNING',
        bowType: 'RECURVE',
        bowCategory: 'OLYMPIC',
        status: 'PUBLISHED',
        createdByMonitorId: 7,
        createdByMonitorName: 'Monitor Uno',
        notes: 'Trabajo técnico',
        cancellationReason: null,
        cancelledAt: null,
        requestedEnrollments: 1,
        confirmedEnrollments: 2,
        rejectedEnrollments: 0,
        createdAt: `${today}T09:00:00`,
        updatedAt: `${today}T09:00:00`
      }
    ]);
    deleteTrainingClass.mockResolvedValue({
      classSessionId: 41,
      deletedEnrollments: 3,
      message: 'La clase y sus inscripciones asociadas se eliminaron definitivamente.'
    });
    vi.spyOn(window, 'confirm').mockReturnValue(true);
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('renders the admin training date view with hard delete messaging', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminTrainingPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: { listTrainingClasses, deleteTrainingClass }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminTrainingPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listTrainingClasses).toHaveBeenCalledWith(today);
    expect(fixture.nativeElement.textContent).toContain('Entrenamientos por fecha');
    expect(fixture.nativeElement.textContent).toContain('eliminación definitiva');
    expect(fixture.nativeElement.textContent).toContain('Monitor Uno');
    expect(fixture.nativeElement.textContent).toContain('Eliminar');
  });

  it('hard deletes the selected class and removes it from the page', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminTrainingPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AdminService,
          useValue: { listTrainingClasses, deleteTrainingClass }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminTrainingPageComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const deleteButton = fixture.nativeElement.querySelector('.danger-button') as HTMLButtonElement;
    deleteButton.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(deleteTrainingClass).toHaveBeenCalledWith(41);
    expect(fixture.nativeElement.textContent).toContain('se eliminaron definitivamente');
    expect(fixture.nativeElement.textContent).not.toContain('Monitor Uno');
  });
});
