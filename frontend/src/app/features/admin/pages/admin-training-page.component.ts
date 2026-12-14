import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AdminTrainingClassSummary } from '../../../core/admin/admin.models';
import { AdminService } from '../../../core/admin/admin.service';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage, toIsoDate } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

const TIME_SLOT_ORDER: Record<string, number> = {
  MORNING: 0,
  AFTERNOON: 1
};

@Component({
  selector: 'app-admin-training-page',
  imports: [RouterLink, SectionCardComponent],
  templateUrl: './admin-training-page.component.html',
  styleUrl: './admin-training-page.component.scss'
})
export class AdminTrainingPageComponent implements OnInit {
  private readonly adminService = inject(AdminService);

  protected readonly today = toIsoDate(new Date());
  protected readonly selectedDate = signal(this.today);
  protected readonly trainingClasses = signal<AdminTrainingClassSummary[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly deletingClassId = signal<number | null>(null);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;
  protected readonly formatEnum = formatEnum;
  protected readonly selectedDateLabel = computed(() => this.formatDate(this.selectedDate(), 'Fecha no disponible'));
  protected readonly totals = computed(() => ({
    total: this.trainingClasses().length,
    requested: this.trainingClasses().reduce((total, classSession) => total + classSession.requestedEnrollments, 0),
    confirmed: this.trainingClasses().reduce((total, classSession) => total + classSession.confirmedEnrollments, 0),
    rejected: this.trainingClasses().reduce((total, classSession) => total + classSession.rejectedEnrollments, 0)
  }));

  ngOnInit(): void {
    void this.loadTrainingClasses();
  }

  protected async updateSelectedDate(value: string): Promise<void> {
    if (!value || value === this.selectedDate()) {
      return;
    }

    this.selectedDate.set(value);
    await this.loadTrainingClasses();
  }

  protected async resetSelectedDate(): Promise<void> {
    if (this.selectedDate() === this.today) {
      return;
    }

    this.selectedDate.set(this.today);
    await this.loadTrainingClasses();
  }

  protected async loadTrainingClasses(): Promise<void> {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      const classes = await this.adminService.listTrainingClasses(this.selectedDate());
      this.trainingClasses.set([...classes].sort((left, right) => this.compareClasses(left, right)));
    } catch (error) {
      this.trainingClasses.set([]);
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar los entrenamientos administrativos en este momento.' }));
    } finally {
      this.isLoading.set(false);
    }
  }

  protected async deleteTrainingClass(classSession: AdminTrainingClassSummary): Promise<void> {
    const confirmed = window.confirm(
      `¿Quieres eliminar definitivamente la clase de ${classSession.createdByMonitorName} del ${this.formatDate(classSession.classDate)}? Esta acción borrará también las inscripciones asociadas.`
    );

    if (!confirmed) {
      return;
    }

    this.deletingClassId.set(classSession.id);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    try {
      const response = await this.adminService.deleteTrainingClass(classSession.id);
      this.trainingClasses.set(this.trainingClasses().filter((currentClass) => currentClass.id !== classSession.id));
      this.successMessage.set(response.message);
    } catch (error) {
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede eliminar la clase en este momento.' }));
    } finally {
      this.deletingClassId.set(null);
    }
  }

  protected isDeleting(classId: number): boolean {
    return this.deletingClassId() === classId;
  }

  private compareClasses(left: AdminTrainingClassSummary, right: AdminTrainingClassSummary): number {
    const slotDifference = (TIME_SLOT_ORDER[left.timeSlot] ?? Number.MAX_SAFE_INTEGER) - (TIME_SLOT_ORDER[right.timeSlot] ?? Number.MAX_SAFE_INTEGER);

    if (slotDifference !== 0) {
      return slotDifference;
    }

    return new Date(left.createdAt).getTime() - new Date(right.createdAt).getTime();
  }
}
