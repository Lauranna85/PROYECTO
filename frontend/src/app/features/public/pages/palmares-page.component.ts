import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { FataLatestRanking, FataRankingGroup, FataSourceSummary } from '../../../core/fata/fata.models';
import { FataService } from '../../../core/fata/fata.service';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

@Component({
  selector: 'app-palmares-page',
  imports: [SectionCardComponent],
  templateUrl: './palmares-page.component.html',
  styleUrl: './palmares-page.component.scss'
})
export class PalmaresPageComponent implements OnInit {
  private readonly fataService = inject(FataService);
  private readonly authState = inject(AuthStateService);

  protected readonly isAuthenticated = this.authState.isAuthenticated;
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;
  protected readonly formatEnum = formatEnum;
  protected readonly sources = signal<FataSourceSummary[]>([]);
  protected readonly selectedSourceCode = signal<string | null>(null);
  protected readonly latestRanking = signal<FataLatestRanking | null>(null);
  protected readonly isSourcesLoading = signal(false);
  protected readonly isRankingLoading = signal(false);
  protected readonly listErrorMessage = signal<string | null>(null);
  protected readonly rankingErrorMessage = signal<string | null>(null);
  protected readonly emptyRankingMessage = signal<string | null>(null);
  protected readonly selectedSource = computed(
    () => this.sources().find((source) => source.sourceCode === this.selectedSourceCode()) ?? null
  );

  ngOnInit(): void {
    void this.loadSources();
  }

  protected async selectSource(sourceCode: string): Promise<void> {
    this.selectedSourceCode.set(sourceCode);
    await this.loadLatestRanking(sourceCode);
  }

  protected sourceLabel(sourceCode: string): string {
    return SOURCE_LABELS[sourceCode] ?? sourceCode.replace(/^FATA_/, '').replaceAll('_', ' ');
  }

  protected sourceSummary(source: FataSourceSummary): string {
    const latestCount = source.latestEntryCount ?? 0;
    return `${latestCount} entradas · ${this.formatSyncStatus(source.latestSyncStatus)}`;
  }

  protected groupTitle(group: FataRankingGroup): string {
    return group.category || group.competitionCategory || 'Grupo sin categoría';
  }

  private async loadSources(): Promise<void> {
    this.isSourcesLoading.set(true);
    this.listErrorMessage.set(null);

    try {
      const sources = await this.fataService.listSources();
      this.sources.set(sources);

      if (sources.length === 0) {
        this.selectedSourceCode.set(null);
        this.latestRanking.set(null);
        return;
      }

      const preferredSource = sources.find((source) => (source.latestEntryCount ?? 0) > 0) ?? sources[0];
      this.selectedSourceCode.set(preferredSource.sourceCode);
      await this.loadLatestRanking(preferredSource.sourceCode);
    } catch (error) {
      this.sources.set([]);
      this.selectedSourceCode.set(null);
      this.latestRanking.set(null);
      this.listErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar las fuentes del palmarés en este momento.' }));
    } finally {
      this.isSourcesLoading.set(false);
    }
  }

  private async loadLatestRanking(sourceCode: string): Promise<void> {
    this.isRankingLoading.set(true);
    this.rankingErrorMessage.set(null);
    this.emptyRankingMessage.set(null);

    try {
      this.latestRanking.set(await this.fataService.getLatestRanking(sourceCode));
    } catch (error) {
      this.latestRanking.set(null);

      if (error instanceof HttpErrorResponse && error.status === 404) {
        this.emptyRankingMessage.set('Todavía no hay un palmarés disponible para la fuente seleccionada.');
      } else {
        this.rankingErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar el palmarés seleccionado en este momento.' }));
      }
    } finally {
      this.isRankingLoading.set(false);
    }
  }

  private formatSyncStatus(status: string | null): string {
    if (!status) {
      return 'Sin sincronización';
    }

    return this.formatEnum(status);
  }
}

const SOURCE_LABELS: Record<string, string> = {
  FATA_SALA_2025_2026: 'Sala 2025-2026',
  FATA_AIRE_LIBRE_2026: 'Aire libre 2026',
  FATA_AIRE_LIBRE_2024_2025: 'Aire libre 2024-2025'
};
