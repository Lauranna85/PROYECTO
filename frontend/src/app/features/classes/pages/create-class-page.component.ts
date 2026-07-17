import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import { ClassSessionSummary, ClassTimeSlot } from '../../../core/classes/class.models';
import { ClassService } from '../../../core/classes/class.service';
import {
  BOW_TYPE_OPTIONS,
  normalizeBowCategorySelection,
  resolveBowCategoryOptions,
  shouldShowBowCategoryChoice
} from '../../../shared/constants/member-options';
import { TIME_SLOT_OPTIONS } from '../../../shared/constants/schedule-options';
import { formatDate, formatEnum, resolveErrorMessage, toIsoDate } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface CreateClassForm {
  classDate: FormControl<string>;
  timeSlot: FormControl<ClassTimeSlot>;
  bowType: FormControl<string>;
  bowCategory: FormControl<string>;
  notes: FormControl<string>;
}

@Component({
  selector: 'app-create-class-page',
  imports: [ReactiveFormsModule, SectionCardComponent],
  templateUrl: './create-class-page.component.html',
  styleUrl: './create-class-page.component.scss'
})
export class CreateClassPageComponent {
  private readonly classService = inject(ClassService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly today = toIsoDate(new Date());
  protected readonly timeSlotOptions: readonly ClassTimeSlot[] = TIME_SLOT_OPTIONS;
  protected readonly bowTypeOptions = BOW_TYPE_OPTIONS;
  protected readonly bowCategoryOptions = signal<readonly string[]>([]);
  protected readonly shouldShowBowCategory = signal(false);
  protected readonly formatDate = formatDate;
  protected readonly formatEnum = formatEnum;
  protected readonly latestCreatedClass = signal<ClassSessionSummary | null>(null);
  protected readonly isSubmitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly createForm = new FormGroup<CreateClassForm>({
    classDate: new FormControl(this.today, {
      nonNullable: true,
      validators: [Validators.required]
    }),
    timeSlot: new FormControl<ClassTimeSlot>('MORNING', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    bowType: new FormControl('RECURVE', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    bowCategory: new FormControl('OLYMPIC', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    notes: new FormControl('', {
      nonNullable: true,
      validators: [Validators.maxLength(1000)]
    })
  });

  constructor() {
    const bowTypeControl = this.createForm.controls.bowType;
    const bowCategoryControl = this.createForm.controls.bowCategory;

    this.syncBowCategoryField(bowTypeControl.value);
    bowTypeControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((value) => {
      this.syncBowCategoryField(value);
    });
    bowCategoryControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.syncBowCategoryField(bowTypeControl.value);
    });
  }

  protected async createClassSession(): Promise<void> {
    if (this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    try {
      const createdClass = await this.classService.createClassSession(this.buildRequest());

      this.latestCreatedClass.set(createdClass);
      this.successMessage.set('La clase se publicó correctamente.');
      this.createForm.reset({
        classDate: this.today,
        timeSlot: 'MORNING',
        bowType: 'RECURVE',
        bowCategory: 'OLYMPIC',
        notes: ''
      });
    } catch (error) {
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede publicar la clase en este momento.' }));
    } finally {
      this.isSubmitting.set(false);
    }
  }

  private buildRequest() {
    const rawValue = this.createForm.getRawValue();

    return {
      classDate: rawValue.classDate,
      timeSlot: rawValue.timeSlot,
      bowType: rawValue.bowType,
      bowCategory: normalizeBowCategorySelection(rawValue.bowType, rawValue.bowCategory),
      notes: rawValue.notes.trim() || null
    };
  }

  private syncBowCategoryField(bowType: string): void {
    this.shouldShowBowCategory.set(shouldShowBowCategoryChoice(bowType));
    this.bowCategoryOptions.set(resolveBowCategoryOptions(bowType));

    const bowCategoryControl = this.createForm.controls.bowCategory;
    const normalizedBowCategory = normalizeBowCategorySelection(bowType, bowCategoryControl.value);

    if (bowCategoryControl.value !== normalizedBowCategory) {
      bowCategoryControl.setValue(normalizedBowCategory, { emitEvent: false });
    }
  }
}
