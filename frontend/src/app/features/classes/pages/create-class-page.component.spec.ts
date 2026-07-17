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

  it('hides the extra bow category selector and normalizes category for non-recurve classes', async () => {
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

    fixture.componentInstance['createForm'].patchValue({ bowType: 'COMPOUND', bowCategory: '' });
    fixture.detectChanges();

    expect(fixture.componentInstance['createForm'].controls.bowCategory.value).toBe('COMPOUND');
    expect(fixture.nativeElement.textContent).not.toContain('Categoría de arco');

    await fixture.componentInstance['createClassSession']();

    expect(createClassSession).toHaveBeenCalledWith(
      expect.objectContaining({
        bowType: 'COMPOUND',
        bowCategory: 'COMPOUND'
      })
    );
  });

  it('only offers olympic and barebow category choices for recurve classes', async () => {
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

    const select = fixture.nativeElement.querySelector('select[formControlName="bowCategory"]') as HTMLSelectElement | null;

    expect(fixture.nativeElement.textContent).toContain('Categoría de arco');
    expect(select).not.toBeNull();
    expect(Array.from(select?.options ?? []).map((option) => option.value)).toEqual(['OLYMPIC', 'BAREBOW']);
  });
});
