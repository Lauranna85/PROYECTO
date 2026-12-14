import { Component, OnInit, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

import {
  AdminCreateFataSourceRequest,
  AdminFataSourceSummary,
  AdminFataSyncRunSummary
} from '../../../core/admin/admin.models';
import { AdminService } from '../../../core/admin/admin.service';
import { formatFataSourceLabel } from '../../../core/fata/fata-source-labels';
import { formatDateTime, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

@Component({
  selector: 'app-admin-fata-page',
  imports: [ReactiveFormsModule, SectionCardComponent],
  templateUrl: './admin-fata-page.component.html',
  styleUrl: './admin-fata-page.component.scss'
})
export class AdminFataPageComponent implements OnInit {
  private readonly adminService = inject(AdminService);

  protected readonly fataSources = signal<AdminFataSourceSummary[]>([]);
  protected readonly isFataLoading = signal(false);
  protected readonly isCreatingSource = signal(false);
  protected readonly syncingSourceCode = signal<string | null>(null);
  protected readonly togglingSourceCode = signal<string | null>(null);
  protected readonly fataErrorMessage = signal<string | null>(null);
  protected readonly fataSuccessMessage = signal<string | null>(null);
  protected readonly competitionTypes = [
    { value: 'SALA', label: 'Sala' },
    { value: 'AIRE_LIBRE', label: 'Aire libre' }
  ] as const;

  protected readonly sourceForm = new FormGroup({
    name: new FormControl('Liga andaluza', { nonNullable: true, validators: [Validators.required, Validators.maxLength(150)] }),
    seasonLabel: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(64)] }),
    competitionType: new FormControl<'SALA' | 'AIRE_LIBRE'>('SALA', { nonNullable: true, validators: [Validators.required] }),
    sourceUrl: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(512)] }),
    active: new FormControl(true, { nonNullable: true })
  });

  async ngOnInit(): Promise<void> {
    await this.loadFataSources();
  }

  protected formatFataSourceLabel(source: AdminFataSourceSummary): string {
    return formatFataSourceLabel(source);
  }

  protected formatEnum(value: string | null): string {
    return formatEnum(value);
  }

  protected buildFreshnessSummary(source: AdminFataSourceSummary): string {
    if (source.latestSnapshotFetchedAt) {
      return `Última sincronización: ${formatDateTime(source.latestSnapshotFetchedAt)}.`;
    }

    return 'Todavía no se han sincronizado los datos de esta fuente.';
  }

  protected buildSyncStatus(source: AdminFataSourceSummary): string {
    if (!source.latestSyncStatus) {
      return 'Sin ejecuciones registradas todavía.';
    }

    const finishedAt = source.latestSyncFinishedAt ? formatDateTime(source.latestSyncFinishedAt) : 'sin finalizar';
    return `Última ejecución: ${formatEnum(source.latestSyncStatus)} · ${finishedAt}.`;
  }

  protected buildEntriesSummary(source: AdminFataSourceSummary): string {
    if (source.latestEntryCount === null) {
      return 'Sin conteo de entradas disponible todavía.';
    }

    return source.latestEntryCount === 1
      ? '1 entrada en la última sincronización.'
      : `${source.latestEntryCount} entradas en la última sincronización.`;
  }

  protected buildRunSummary(run: AdminFataSyncRunSummary): string {
    const timeLabel = run.finishedAt ? formatDateTime(run.finishedAt) : formatDateTime(run.startedAt);

    if (run.entriesImported === null) {
      return `${formatEnum(run.status)} · ${timeLabel}`;
    }

    return `${formatEnum(run.status)} · ${run.entriesImported} entradas · ${timeLabel}`;
  }

  protected canSync(source: AdminFataSourceSummary): boolean {
    return source.active && source.syncSupported;
  }

  protected async createSource(): Promise<void> {
    if (this.sourceForm.invalid) {
      this.sourceForm.markAllAsTouched();
      this.fataErrorMessage.set('Revisa los datos de la nueva fuente FATA antes de guardarla.');
      return;
    }

    this.isCreatingSource.set(true);
    this.fataErrorMessage.set(null);
    this.fataSuccessMessage.set(null);

    try {
      const payload = this.sourceForm.getRawValue() as AdminCreateFataSourceRequest;
      const createdSource = await this.adminService.createFataSource(payload);
      this.sourceForm.reset({
        name: payload.name,
        seasonLabel: '',
        competitionType: payload.competitionType,
        sourceUrl: '',
        active: true
      });
      this.fataSuccessMessage.set(`Fuente creada: ${this.formatFataSourceLabel(createdSource)}.`);
      await this.loadFataSources();
    } catch (error) {
      this.fataErrorMessage.set(
        resolveErrorMessage(error, { fallback: 'No se pudo guardar la nueva fuente FATA.' })
      );
    } finally {
      this.isCreatingSource.set(false);
    }
  }

  protected async syncFataSource(sourceCode: string): Promise<void> {
    this.syncingSourceCode.set(sourceCode);
    this.fataErrorMessage.set(null);
    this.fataSuccessMessage.set(null);

    try {
      const response = await this.adminService.syncFataSource(sourceCode);
      const source = this.fataSources().find((item) => item.sourceCode === sourceCode);
      this.fataSuccessMessage.set(
        `Sincronización completada para ${source ? this.formatFataSourceLabel(source) : sourceCode} con ${response.entriesImported} entradas importadas.`
      );
    } catch (error) {
      this.fataErrorMessage.set(
        resolveErrorMessage(error, { fallback: 'No se pudo lanzar la sincronización manual de FATA.' })
      );
    } finally {
      this.syncingSourceCode.set(null);
      await this.loadFataSources();
    }
  }

  protected async toggleSourceActivation(source: AdminFataSourceSummary): Promise<void> {
    this.togglingSourceCode.set(source.sourceCode);
    this.fataErrorMessage.set(null);
    this.fataSuccessMessage.set(null);

    try {
      const updatedSource = await this.adminService.updateFataSourceActivation(source.sourceCode, !source.active);
      this.fataSuccessMessage.set(
        `${this.formatFataSourceLabel(updatedSource)} ahora está ${updatedSource.active ? 'activa' : 'inactiva'}.`
      );
      await this.loadFataSources();
    } catch (error) {
      this.fataErrorMessage.set(
        resolveErrorMessage(error, { fallback: 'No se pudo actualizar el estado de la fuente FATA.' })
      );
    } finally {
      this.togglingSourceCode.set(null);
    }
  }

  protected async refreshSources(): Promise<void> {
    await this.loadFataSources();
  }

  protected hasFieldError(controlName: 'name' | 'seasonLabel' | 'competitionType' | 'sourceUrl'): boolean {
    const control = this.sourceForm.controls[controlName];
    return control.invalid && (control.dirty || control.touched);
  }

  private async loadFataSources(): Promise<void> {
    this.isFataLoading.set(true);
    this.fataErrorMessage.set(null);

    try {
      this.fataSources.set(await this.adminService.listFataSources());
    } catch (error) {
      this.fataSources.set([]);
      this.fataErrorMessage.set(
        resolveErrorMessage(error, { fallback: 'No se puede cargar el estado operativo de FATA ahora mismo.' })
      );
    } finally {
      this.isFataLoading.set(false);
    }
  }
}
