import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import {
  ClassEnrollmentResponse,
  ClassEnrollmentStatus,
  ClassSessionSummary,
  ClassTimeSlot,
  PendingClassEnrollment
} from '../../../core/classes/class.models';
import { ClassService } from '../../../core/classes/class.service';
import { BOW_CATEGORY_OPTIONS, BOW_TYPE_OPTIONS } from '../../../shared/constants/member-options';
import { TIME_SLOT_OPTIONS } from '../../../shared/constants/schedule-options';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage, toIsoDate } from '../../../shared/utils/page-helpers';
import { isMonitorOrAdminRole, isStudentRole } from '../../../shared/utils/role-policies';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface CreateClassForm {
  classDate: FormControl<string>;
  timeSlot: FormControl<ClassTimeSlot>;
  bowType: FormControl<string>;
  bowCategory: FormControl<string>;
  notes: FormControl<string>;
}

@Component({
  selector: 'app-classes-page',
  imports: [ReactiveFormsModule, SectionCardComponent],
  templateUrl: './classes-page.component.html',
  styleUrl: './classes-page.component.scss'
})
export class ClassesPageComponent {
  private readonly authState = inject(AuthStateService);
  private readonly classService = inject(ClassService);

  protected readonly member = this.authState.member;
  protected readonly roles = computed(() => this.member()?.roles ?? []);
  protected readonly isPrivileged = computed(() => isMonitorOrAdminRole(this.roles()));
  protected readonly isStudent = computed(() => isStudentRole(this.roles()));
  protected readonly today = toIsoDate(new Date());
  protected readonly timeSlotOptions: readonly ClassTimeSlot[] = TIME_SLOT_OPTIONS;
  protected readonly bowTypeOptions = BOW_TYPE_OPTIONS;
  protected readonly bowCategoryOptions = BOW_CATEGORY_OPTIONS;
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = (value: string | null) => formatDateTime(value, 'Sin revisar');
  protected readonly formatEnum = formatEnum;
  protected readonly classes = signal<ClassSessionSummary[]>([]);
  protected readonly pendingEnrollments = signal<PendingClassEnrollment[]>([]);
  protected readonly latestEnrollmentAction = signal<ClassEnrollmentResponse | null>(null);
  protected readonly latestCreatedClass = signal<ClassSessionSummary | null>(null);
  protected readonly isClassesLoading = signal(false);
  protected readonly isCreateSubmitting = signal(false);
  protected readonly isPendingLoading = signal(false);
  protected readonly busyActionKey = signal<string | null>(null);
  protected readonly classesErrorMessage = signal<string | null>(null);
  protected readonly createErrorMessage = signal<string | null>(null);
  protected readonly pendingErrorMessage = signal<string | null>(null);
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
    void this.loadClasses();

    if (this.isPrivileged()) {
      void this.loadPendingEnrollments();
    }
  }

  protected async loadClasses(): Promise<void> {
    this.isClassesLoading.set(true);
    this.classesErrorMessage.set(null);

    try {
      this.classes.set(await this.classService.listClasses());
    } catch (error) {
      this.classes.set([]);
      this.classesErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar las clases en este momento.' }));
    } finally {
      this.isClassesLoading.set(false);
    }
  }

  protected async createClassSession(): Promise<void> {
    if (!this.isPrivileged()) {
      return;
    }

    if (this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }

    this.isCreateSubmitting.set(true);
    this.createErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const rawValue = this.createForm.getRawValue();
      const createdClass = await this.classService.createClassSession({
        classDate: rawValue.classDate,
        timeSlot: rawValue.timeSlot,
        bowType: rawValue.bowType,
        bowCategory: rawValue.bowCategory,
        notes: rawValue.notes.trim() || null
      });

      this.latestCreatedClass.set(createdClass);
      this.latestEnrollmentAction.set(null);
      this.successMessage.set('La clase se publicó correctamente.');
      await this.loadClasses();
      await this.loadPendingEnrollments();
    } catch (error) {
      this.createErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede publicar la clase en este momento.' }));
    } finally {
      this.isCreateSubmitting.set(false);
    }
  }

  protected async enrollInClass(classSessionId: number): Promise<void> {
    await this.runEnrollmentAction(
      `enroll-${classSessionId}`,
      () => this.classService.enrollInClass(classSessionId),
      'La solicitud de inscripción se envió correctamente.'
    );
  }

  protected async loadPendingEnrollments(): Promise<void> {
    if (!this.isPrivileged()) {
      return;
    }

    this.isPendingLoading.set(true);
    this.pendingErrorMessage.set(null);

    try {
      this.pendingEnrollments.set(await this.classService.loadPendingEnrollments());
    } catch (error) {
      this.pendingEnrollments.set([]);
      this.pendingErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar las inscripciones pendientes en este momento.' }));
    } finally {
      this.isPendingLoading.set(false);
    }
  }

  protected async confirmEnrollment(classSessionId: number, enrollmentId: number): Promise<void> {
    await this.runEnrollmentAction(
      `confirm-${enrollmentId}`,
      () => this.classService.confirmEnrollment(classSessionId, enrollmentId),
      'La inscripción se confirmó correctamente.'
    );
  }

  protected async rejectEnrollment(classSessionId: number, enrollmentId: number): Promise<void> {
    await this.runEnrollmentAction(
      `reject-${enrollmentId}`,
      () => this.classService.rejectEnrollment(classSessionId, enrollmentId),
      'La inscripción se rechazó correctamente.'
    );
  }

  protected canEnroll(classSession: ClassSessionSummary): boolean {
    return this.isStudent() && classSession.status === 'PUBLISHED' && classSession.currentUserEnrollmentId === null;
  }

  protected isBusy(action: string, id: number): boolean {
    return this.busyActionKey() === `${action}-${id}`;
  }

  protected enrollmentLabel(status: ClassEnrollmentStatus | null): string {
    if (!status) {
      return 'Sin inscripción';
    }

    return this.formatEnum(status);
  }

  private async runEnrollmentAction(
    actionKey: string,
    action: () => Promise<ClassEnrollmentResponse>,
    successMessage: string
  ): Promise<void> {
    this.busyActionKey.set(actionKey);
    this.createErrorMessage.set(null);
    this.pendingErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const response = await action();
      this.latestEnrollmentAction.set(response);
      this.latestCreatedClass.set(null);
      this.successMessage.set(successMessage);
      await this.loadClasses();

      if (this.isPrivileged()) {
        await this.loadPendingEnrollments();
      }
    } catch (error) {
      this.createErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede actualizar la inscripción a la clase en este momento.' }));
    } finally {
      this.busyActionKey.set(null);
    }
  }
}
