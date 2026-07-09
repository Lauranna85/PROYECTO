import { Component, OnInit, computed, inject, signal } from '@angular/core';

import { AdminService } from '../../../core/admin/admin.service';
import { FataSourceSummary } from '../../../core/fata/fata.models';
import { formatFataSourceLabel } from '../../../core/fata/fata-source-labels';
import { FataService } from '../../../core/fata/fata.service';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

@Component({
  selector: 'app-admin-fata-page',
  imports: [SectionCardComponent],
  templateUrl: './admin-fata-page.component.html',
  styleUrl: './admin-fata-page.component.scss'
})
export class AdminFataPageComponent implements OnInit {
  private readonly adminService = inject(AdminService);
  private readonly fataService = inject(FataService);

  protected readonly fataSources = signal<FataSourceSummary[]>([]);
  protected readonly isFataLoading = signal(false);
  protected readonly syncingSourceCode = signal<string | null>(null);
  protected readonly fataErrorMessage = signal<string | null>(null);
  protected readonly fataSuccessMessage = signal<string | null>(null);
  protected readonly syncableFataSources = computed(() =>
    this.fataSources().filter((source) => source.active && source.syncSupported)
  );

  async ngOnInit(): Promise<void> {
    await this.loadFataSources();
  }

  protected formatFataSourceLabel(sourceCode: string): string {
    return formatFataSourceLabel(sourceCode);
  }

  protected buildSyncStatus(source: FataSourceSummary): string {
    if (source.latestSyncFinishedAt) {
      return `Última sincronización: ${this.formatDateTime(source.latestSyncFinishedAt)}`;
    }

    if (source.latestSyncStartedAt) {
      return `Sincronización iniciada: ${this.formatDateTime(source.latestSyncStartedAt)}`;
    }

    return 'Sin historial de sincronización disponible.';
  }

  protected buildEntriesSummary(source: FataSourceSummary): string {
    if (source.latestEntryCount === null) {
      return 'Entradas importadas pendientes de registro.';
    }

    return source.latestEntryCount === 1
      ? '1 entrada importada en la última sincronización.'
      : `${source.latestEntryCount} entradas importadas en la última sincronización.`;
  }

  protected async syncFataSource(sourceCode: string): Promise<void> {
    this.syncingSourceCode.set(sourceCode);
    this.fataErrorMessage.set(null);
    this.fataSuccessMessage.set(null);

    try {
      const response = await this.adminService.syncFataSource(sourceCode);
      this.fataSuccessMessage.set(
        `Sincronización completada para ${this.formatFataSourceLabel(sourceCode)} con ${response.entriesImported} entradas importadas.`
      );
    } catch {
      this.fataErrorMessage.set('No se pudo lanzar la sincronización manual de FATA.');
    } finally {
      this.syncingSourceCode.set(null);
      await this.loadFataSources();
    }
  }

  protected async refreshSources(): Promise<void> {
    await this.loadFataSources();
  }

  private async loadFataSources(): Promise<void> {
    this.isFataLoading.set(true);
    this.fataErrorMessage.set(null);

    try {
      this.fataSources.set(await this.fataService.listSources());
    } catch {
      this.fataSources.set([]);
      this.fataErrorMessage.set('No se puede cargar el estado de sincronización de FATA ahora mismo.');
    } finally {
      this.isFataLoading.set(false);
    }
  }

  private formatDateTime(value: string): string {
    return new Intl.DateTimeFormat('es-ES', {
      dateStyle: 'short',
      timeStyle: 'short'
    }).format(new Date(value));
  }
}
