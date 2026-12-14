import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { formatFataSourceLabel } from '../../../core/fata/fata-source-labels';
import { FataLatestRanking, FataRankingEntry, FataRankingGroup, FataSourceSummary } from '../../../core/fata/fata.models';
import { FataService } from '../../../core/fata/fata.service';
import { formatDate, formatDateTime, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface FataRankingFilterForm {
  athleteQuery: FormControl<string>;
}

@Component({
  selector: 'app-member-palmares-page',
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent],
  templateUrl: './palmares-page.component.html',
  styleUrl: './palmares-page.component.scss'
})
export class MemberPalmaresPageComponent implements OnInit {
  private readonly defaultPodiumSize = 3;
  private readonly authState = inject(AuthStateService);
  private readonly fataService = inject(FataService);

  protected readonly isAuthenticated = this.authState.isAuthenticated;
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;
  protected readonly fataSources = signal<FataSourceSummary[]>([]);
  protected readonly selectedFataSourceCode = signal<string | null>(null);
  protected readonly latestFataRanking = signal<FataLatestRanking | null>(null);
  protected readonly hasLoadedFataRanking = signal(false);
  protected readonly isShowingFullFataRanking = signal(false);
  protected readonly fataRankingSearchQuery = signal('');
  protected readonly isFataSourcesLoading = signal(false);
  protected readonly isFataRankingLoading = signal(false);
  protected readonly fataListErrorMessage = signal<string | null>(null);
  protected readonly fataRankingErrorMessage = signal<string | null>(null);
  protected readonly fataEmptyRankingMessage = signal<string | null>(null);
  protected readonly fataSearchEmptyMessage = computed(() => {
    const ranking = this.latestFataRanking();
    const query = this.fataRankingSearchQuery();

    if (!ranking || !query || this.displayedFataRankingGroups().length > 0) {
      return null;
    }

    return `No hay deportistas que coincidan con “${query}” en la fuente seleccionada.`;
  });
  protected readonly selectedFataSource = computed(
    () => this.fataSources().find((source) => source.sourceCode === this.selectedFataSourceCode()) ?? null
  );
  protected readonly hasSelectedFataSource = computed(() => this.selectedFataSourceCode() !== null);
  protected readonly displayedFataRankingGroups = computed(() => {
    const ranking = this.latestFataRanking();

    if (!ranking) {
      return [];
    }

    if (this.isShowingFullFataRanking()) {
      return ranking.groups;
    }

    const normalizedQuery = this.normalizeQuery(this.fataRankingSearchQuery());
    if (!normalizedQuery) {
      return this.buildDefaultFataRankingGroups(ranking);
    }

    return ranking.groups
      .map((group) => ({
        ...group,
        entries: group.entries.filter((entry) => this.matchesAthleteQuery(entry, normalizedQuery))
      }))
      .filter((group) => group.entries.length > 0);
  });
  protected readonly fataRankingFilterForm = new FormGroup<FataRankingFilterForm>({
    athleteQuery: new FormControl('', { nonNullable: true })
  });

  ngOnInit(): void {
    void this.loadFataSources();
  }

  protected async selectFataSource(sourceCode: string): Promise<void> {
    this.selectedFataSourceCode.set(sourceCode);
    this.resetFataRankingView();
    await this.ensureLatestFataRankingLoaded();
  }

  protected async handleFataSourceSelection(sourceCode: string): Promise<void> {
    if (!sourceCode) {
      this.selectedFataSourceCode.set(null);
      this.resetFataRankingView();
      return;
    }

    if (sourceCode === this.selectedFataSourceCode()) {
      return;
    }

    await this.selectFataSource(sourceCode);
  }

  protected async searchFataRanking(): Promise<void> {
    const athleteQuery = this.fataRankingFilterForm.controls.athleteQuery.value.trim();
    this.fataRankingSearchQuery.set(athleteQuery);
    this.isShowingFullFataRanking.set(false);

    await this.ensureLatestFataRankingLoaded();
  }

  protected async showFullFataRanking(): Promise<void> {
    this.fataRankingFilterForm.controls.athleteQuery.setValue('');
    this.fataRankingSearchQuery.set('');
    this.isShowingFullFataRanking.set(true);
    await this.ensureLatestFataRankingLoaded();
  }

  protected clearFataRankingView(): void {
    this.fataRankingFilterForm.reset({ athleteQuery: '' });
    this.fataRankingSearchQuery.set('');
    this.isShowingFullFataRanking.set(false);
    this.fataRankingErrorMessage.set(null);
    this.fataEmptyRankingMessage.set(null);
  }

  protected fataSourceLabel(source: FataSourceSummary): string {
    return formatFataSourceLabel(source);
  }

  protected fataSourceOperationalNote(source: FataSourceSummary): string {
    if (source.latestSyncErrorMessage) {
      return `Último fallo: ${source.latestSyncErrorMessage}`;
    }

    if (source.latestSuccessfulSyncFinishedAt) {
      return `Última sincronización válida: ${formatDateTime(source.latestSuccessfulSyncFinishedAt)}`;
    }

    return 'Todavía no hay una sincronización válida publicada.';
  }

  protected selectedFataSourceLabel(sourceCode: string): string {
    const source = this.selectedFataSource();
    return source ? this.fataSourceLabel(source) : sourceCode;
  }

  protected fataGroupTitle(group: FataRankingGroup): string {
    return group.category || group.competitionCategory || 'Grupo sin categoría';
  }

  private async loadFataSources(): Promise<void> {
    this.isFataSourcesLoading.set(true);
    this.fataListErrorMessage.set(null);

    try {
      const sources = await this.fataService.listSources();
      this.fataSources.set(sources);

      if (sources.length === 0) {
        this.selectedFataSourceCode.set(null);
        this.latestFataRanking.set(null);
        return;
      }

      this.selectedFataSourceCode.set(null);
      this.resetFataRankingView();
    } catch (error) {
      this.fataSources.set([]);
      this.selectedFataSourceCode.set(null);
      this.latestFataRanking.set(null);
      this.fataListErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar las clasificaciones de la FATA en este momento.' }));
    } finally {
      this.isFataSourcesLoading.set(false);
    }
  }

  private async loadLatestFataRanking(sourceCode: string): Promise<void> {
    this.isFataRankingLoading.set(true);
    this.fataRankingErrorMessage.set(null);
    this.fataEmptyRankingMessage.set(null);

    try {
      this.latestFataRanking.set(await this.fataService.getLatestRanking(sourceCode));
      this.hasLoadedFataRanking.set(true);
    } catch (error) {
      this.latestFataRanking.set(null);
      this.hasLoadedFataRanking.set(false);

      if (error instanceof HttpErrorResponse && error.status === 404) {
        this.fataEmptyRankingMessage.set('Todavía no hay una clasificación disponible para la fuente seleccionada.');
      } else {
        this.fataRankingErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar la clasificación seleccionada en este momento.' }));
      }
    } finally {
      this.isFataRankingLoading.set(false);
    }
  }

  private async ensureLatestFataRankingLoaded(): Promise<void> {
    const sourceCode = this.selectedFataSourceCode();

    if (!sourceCode) {
      return;
    }

    if (this.hasLoadedFataRanking()) {
      this.fataRankingErrorMessage.set(null);
      this.fataEmptyRankingMessage.set(null);
      return;
    }

    await this.loadLatestFataRanking(sourceCode);
  }

  private resetFataRankingView(): void {
    this.latestFataRanking.set(null);
    this.hasLoadedFataRanking.set(false);
    this.isShowingFullFataRanking.set(false);
    this.fataRankingSearchQuery.set('');
    this.fataRankingFilterForm.reset({ athleteQuery: '' });
    this.fataRankingErrorMessage.set(null);
    this.fataEmptyRankingMessage.set(null);
  }

  private buildDefaultFataRankingGroups(ranking: FataLatestRanking): FataRankingGroup[] {
    return ranking.groups
      .map((group) => ({
        ...group,
        entries: group.entries.slice(0, this.defaultPodiumSize)
      }))
      .filter((group) => group.entries.length > 0);
  }

  private matchesAthleteQuery(entry: FataRankingEntry, normalizedQuery: string): boolean {
    return this.normalizeQuery(entry.athleteName).includes(normalizedQuery);
  }

  private normalizeQuery(value: string): string {
    return value
      .normalize('NFD')
      .replace(/\p{Diacritic}/gu, '')
      .toLocaleLowerCase()
      .trim();
  }
}
