import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { ClassService } from '../../../core/classes/class.service';
import { CreateClassPageComponent } from './create-class-page.component';

describe('CreateClassPageComponent', () => {
  const createClassSession = vi.fn();

  beforeEach(() => {
    createClassSession.mockResolvedValue({
      id: 10,
      classDate: '2026-06-30',
      timeSlot: 'MORNING',
      bowType: 'RECURVE',
      bowCategory: 'OLYMPIC',
      status: 'PUBLISHED'
    });
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  it('publishes a class from the dedicated create screen', async () => {
    await TestBed.configureTestingModule({
      imports: [CreateClassPageComponent],
      providers: [
        {
          provide: ClassService,
          useValue: {
            createClassSession
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(CreateClassPageComponent);
    fixture.detectChanges();

    const form = fixture.nativeElement.querySelector('form') as HTMLFormElement;
    form.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    fixture.detectChanges();

    expect(createClassSession).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('La clase se publicó correctamente.');
    expect(fixture.nativeElement.textContent).toContain('Última clase publicada');
  });
});
