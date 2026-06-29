import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import {
  ClassEnrollmentResponse,
  ClassEnrollmentStatus,
  ClassSessionSummary,
  ClassStudentEnrollmentSummary,
  ClassTimeSlot,
  PendingClassEnrollment
} from '../../../core/classes/class.models';
import { ClassService } from '../../../core/classes/class.service';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage, toIsoDate } from '../../../shared/utils/page-helpers';
import { isAdminRole, isMonitorOrAdminRole, isStudentRole } from '../../../shared/utils/role-policies';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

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
  protected readonly isAdmin = computed(() => isAdminRole(this.roles()));
  protected readonly isMonitor = computed(() => this.isPrivileged() && !this.isAdmin());
  protected readonly today = toIsoDate(new Date());
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = (value: string | null) => formatDateTime(value, 'Sin revisar');
  protected readonly formatEnum = formatEnum;
  protected readonly classes = signal<ClassSessionSummary[]>([]);
  protected readonly selectedScheduleDate = signal(this.today);
  protected readonly pendingEnrollments = signal<PendingClassEnrollment[]>([]);
  protected readonly latestEnrollmentAction = signal<ClassEnrollmentResponse | null>(null);
  protected readonly latestCancelledClass = signal<ClassSessionSummary | null>(null);
  protected readonly isClassesLoading = signal(false);
  protected readonly isPendingLoading = signal(false);
  protected readonly isCancelSubmitting = signal(false);
  protected readonly busyActionKey = signal<string | null>(null);
  protected readonly cancellationTargetClassId = signal<number | null>(null);
  protected readonly classesErrorMessage = signal<string | null>(null);
  protected readonly createErrorMessage = signal<string | null>(null);
  protected readonly pendingErrorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly visibleClasses = computed(() => {
    const selectedDate = this.selectedScheduleDate();

    let filteredClasses = this.classes().filter((classSession) => classSession.classDate === selectedDate);

    if (this.isStudent()) {
      filteredClasses = filteredClasses.filter(
        (classSession) =>
          classSession.status === 'PUBLISHED' ||
          (classSession.status === 'CANCELLED' && classSession.currentUserEnrollmentStatus === 'CONFIRMED')
      );
    } else if (this.isMonitor()) {
      const currentMemberId = this.member()?.id;
      filteredClasses = filteredClasses.filter((classSession) => classSession.createdByMonitorId === currentMemberId);
    }

    return [...filteredClasses].sort((left: ClassSessionSummary, right: ClassSessionSummary) =>
      this.compareVisibleClasses(left, right)
    );
  });
  protected readonly scheduleHeading = computed(() => {
    if (this.isStudent()) {
      return 'Clases por fecha';
    }

    if (this.isMonitor()) {
      return 'Mi agenda de clases';
    }

    return 'Agenda de clases por fecha';
  });
  protected readonly scheduleDescription = computed(() => {
    if (this.isStudent()) {
      return 'Selecciona un día en el calendario para ver las clases publicadas de esa fecha e inscribirte si te interesa.';
    }

    if (this.isMonitor()) {
      return 'Selecciona un día para revisar de forma clara las clases que impartes y su estado en la agenda.';
    }

    return 'Selecciona un día para consultar las clases programadas y revisar su estado.';
  });
  protected readonly cancelReasonControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.maxLength(1000)]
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

  protected canCancel(classSession: ClassSessionSummary): boolean {
    if (!this.isPrivileged() || classSession.status !== 'PUBLISHED') {
      return false;
    }

    return this.isAdmin() || classSession.createdByMonitorId === this.member()?.id;
  }

  protected openCancellationForm(classSession: ClassSessionSummary): void {
    if (!this.canCancel(classSession)) {
      return;
    }

    this.cancellationTargetClassId.set(classSession.id);
    this.cancelReasonControl.setValue('');
    this.cancelReasonControl.markAsPristine();
    this.cancelReasonControl.markAsUntouched();
    this.createErrorMessage.set(null);
    this.successMessage.set(null);
  }

  protected closeCancellationForm(): void {
    this.cancellationTargetClassId.set(null);
    this.cancelReasonControl.setValue('');
  }

  protected async cancelClassSession(classSession: ClassSessionSummary): Promise<void> {
    if (!this.canCancel(classSession)) {
      return;
    }

    if (this.cancelReasonControl.invalid) {
      this.cancelReasonControl.markAsTouched();
      return;
    }

    this.isCancelSubmitting.set(true);
    this.createErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const cancelledClass = await this.classService.cancelClassSession(classSession.id, {
        reason: this.cancelReasonControl.getRawValue().trim()
      });

      this.latestCancelledClass.set(cancelledClass);
      this.latestEnrollmentAction.set(null);
      this.successMessage.set('La clase se canceló correctamente.');
      this.closeCancellationForm();
      await this.loadClasses();
      await this.loadPendingEnrollments();
    } catch (error) {
      this.createErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cancelar la clase en este momento.' }));
    } finally {
      this.isCancelSubmitting.set(false);
    }
  }

  protected updateSelectedScheduleDate(date: string): void {
    this.selectedScheduleDate.set(date);
  }

  protected resetSelectedScheduleDate(): void {
    this.selectedScheduleDate.set(this.today);
  }

  protected selectedScheduleDateLabel(): string {
    return formatDate(this.selectedScheduleDate(), 'Sin fecha seleccionada');
  }

  protected emptyScheduleMessage(): string {
    if (this.isStudent()) {
      return 'No hay clases publicadas para el día seleccionado.';
    }

    if (this.isMonitor()) {
      return 'No impartes clases en el día seleccionado.';
    }

    return 'No hay clases programadas para el día seleccionado.';
  }

  protected selectedDaySummaryMessage(): string {
    const visibleCount = this.visibleClasses().length;
    const cancelledCount = this.visibleClasses().filter(
      (classSession: ClassSessionSummary) => classSession.status === 'CANCELLED'
    ).length;
    const classLabel = visibleCount === 1 ? 'clase' : 'clases';
    const cancelledLabel = cancelledCount === 1 ? 'cancelada' : 'canceladas';

    if (this.isStudent()) {
      return visibleCount === 1
        ? 'Esta es tu vista del día seleccionado.'
        : 'Estas son tus clases visibles del día seleccionado.';
    }

    if (this.isMonitor()) {
      return cancelledCount > 0
        ? `Tienes ${visibleCount} ${classLabel} en esta fecha, ${cancelledCount} ${cancelledLabel}.`
        : `Tienes ${visibleCount} ${classLabel} en esta fecha.`;
    }

    return cancelledCount > 0
      ? `Hay ${visibleCount} ${classLabel} en esta fecha, ${cancelledCount} ${cancelledLabel}.`
      : visibleCount === 1
        ? 'Hay 1 clase programada para esta fecha.'
        : `Hay ${visibleCount} clases programadas para esta fecha.`;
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

  protected showsCancellationNotice(classSession: ClassSessionSummary): boolean {
    return classSession.status === 'CANCELLED' && !!classSession.cancellationReason;
  }

  protected cancellationDateLabel(classSession: ClassSessionSummary): string {
    return formatDateTime(classSession.cancelledAt, 'Fecha no disponible');
  }

  protected studentEnrollmentSummary(classSession: ClassSessionSummary): string {
    if (classSession.status === 'CANCELLED' && classSession.currentUserEnrollmentStatus === 'CONFIRMED') {
      return 'Tu plaza estaba confirmada antes de la cancelación.';
    }

    return this.enrollmentLabel(classSession.currentUserEnrollmentStatus);
  }

  protected studentEnrollmentsByStatus(
    classSession: ClassSessionSummary,
    status: ClassEnrollmentStatus
  ): ClassStudentEnrollmentSummary[] {
    return classSession.studentEnrollments.filter((enrollment) => enrollment.status === status);
  }

  protected hasStudentRoster(classSession: ClassSessionSummary): boolean {
    return classSession.studentEnrollments.length > 0;
  }

  private compareVisibleClasses(left: ClassSessionSummary, right: ClassSessionSummary): number {
    const slotComparison = this.timeSlotOrder(left.timeSlot) - this.timeSlotOrder(right.timeSlot);
    if (slotComparison !== 0) {
      return slotComparison;
    }

    const statusComparison = this.statusOrder(left.status) - this.statusOrder(right.status);
    if (statusComparison !== 0) {
      return statusComparison;
    }

    const creatorComparison = left.createdByMonitorName.localeCompare(right.createdByMonitorName, 'es');
    if (creatorComparison !== 0) {
      return creatorComparison;
    }

    return left.id - right.id;
  }

  private timeSlotOrder(timeSlot: ClassTimeSlot): number {
    return timeSlot === 'MORNING' ? 0 : 1;
  }

  private statusOrder(status: ClassSessionSummary['status']): number {
    if (status === 'PUBLISHED') {
      return 0;
    }
    if (status === 'CANCELLED') {
      return 1;
    }
    return 2;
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
