import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { formatFataSourceLabel } from '../../../core/fata/fata-source-labels';
import { FataLatestRanking, FataRankingGroup, FataSourceSummary } from '../../../core/fata/fata.models';
import { FataService } from '../../../core/fata/fata.service';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

@Component({
  selector: 'app-fata-rankings-page',
  imports: [SectionCardComponent],
  templateUrl: './fata-rankings-page.component.html',
  styleUrl: './fata-rankings-page.component.scss'
})
export class FataRankingsPageComponent implements OnInit {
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

  protected sourceLabel(source: FataSourceSummary): string {
    return formatFataSourceLabel(source);
  }

  protected sourceSummary(source: FataSourceSummary): string {
    const latestCount = source.latestEntryCount ?? 0;
    const freshness = source.latestSnapshotFetchedAt
      ? `Snapshot ${formatDateTime(source.latestSnapshotFetchedAt)}`
      : 'Sin snapshot';
    return `${latestCount} entradas · ${this.formatSyncStatus(source.latestSyncStatus)} · ${freshness}`;
  }

  protected sourceOperationalNote(source: FataSourceSummary): string {
    if (source.latestSyncErrorMessage) {
      return `Último fallo: ${source.latestSyncErrorMessage}`;
    }

    if (source.latestSuccessfulSyncFinishedAt) {
      return `Última sincronización válida: ${formatDateTime(source.latestSuccessfulSyncFinishedAt)}`;
    }

    return 'Todavía no hay una sincronización válida publicada.';
  }

  protected selectedSourceLabel(sourceCode: string): string {
    const source = this.selectedSource();
    return source ? this.sourceLabel(source) : sourceCode;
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
      this.listErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar las clasificaciones FATA en este momento.' }));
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
        this.emptyRankingMessage.set('Todavía no hay una clasificación disponible para la fuente seleccionada.');
      } else {
        this.rankingErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar la clasificación seleccionada en este momento.' }));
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
