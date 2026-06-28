import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import {
  ChampionshipDetail,
  ChampionshipParticipationNoticeResponse,
  ChampionshipResult,
  ChampionshipSummary
} from '../../../core/championships/championship.models';
import { ChampionshipService } from '../../../core/championships/championship.service';
import { formatDate, formatDateTime, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { isAdminRole } from '../../../shared/utils/role-policies';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface ChampionshipFilterForm {
  query: FormControl<string>;
  activeState: FormControl<'ALL' | 'ACTIVE' | 'INACTIVE'>;
}

interface ParticipationNoticeForm {
  notes: FormControl<string>;
}

@Component({
  selector: 'app-championships-page',
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent],
  templateUrl: './championships-page.component.html',
  styleUrl: './championships-page.component.scss'
})
export class ChampionshipsPageComponent implements OnInit {
  private readonly authState = inject(AuthStateService);
  private readonly championshipService = inject(ChampionshipService);

  protected readonly member = this.authState.member;
  protected readonly isAdmin = computed(() => isAdminRole(this.member()?.roles));
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;
  protected readonly formatEnum = formatEnum;
  protected readonly championships = signal<ChampionshipSummary[]>([]);
  protected readonly selectedChampionshipId = signal<number | null>(null);
  protected readonly selectedChampionship = signal<ChampionshipDetail | null>(null);
  protected readonly selectedChampionshipResults = signal<ChampionshipResult[]>([]);
  protected readonly myResults = signal<ChampionshipResult[]>([]);
  protected readonly latestParticipationNotice = signal<ChampionshipParticipationNoticeResponse | null>(null);
  protected readonly isListLoading = signal(false);
  protected readonly isDetailLoading = signal(false);
  protected readonly isResultsLoading = signal(false);
  protected readonly isMyResultsLoading = signal(false);
  protected readonly isNoticeSubmitting = signal(false);
  protected readonly listErrorMessage = signal<string | null>(null);
  protected readonly detailErrorMessage = signal<string | null>(null);
  protected readonly resultsErrorMessage = signal<string | null>(null);
  protected readonly myResultsErrorMessage = signal<string | null>(null);
  protected readonly actionErrorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly filterForm = new FormGroup<ChampionshipFilterForm>({
    query: new FormControl('', { nonNullable: true }),
    activeState: new FormControl<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL', { nonNullable: true })
  });
  protected readonly participationNoticeForm = new FormGroup<ParticipationNoticeForm>({
    notes: new FormControl('', {
      nonNullable: true,
      validators: [Validators.maxLength(1000)]
    })
  });

  ngOnInit(): void {
    void this.loadChampionships();
    void this.loadMyResults();
  }

  protected async loadChampionships(preferredChampionshipId?: number | null): Promise<void> {
    this.isListLoading.set(true);
    this.listErrorMessage.set(null);

    try {
      const filters = this.filterForm.getRawValue();
      const championships = await this.championshipService.listChampionships({
        q: filters.query.trim() || null,
        active: this.mapActiveState(filters.activeState)
      });

      this.championships.set(championships);

      if (championships.length === 0) {
        this.selectedChampionshipId.set(null);
        this.selectedChampionship.set(null);
        this.selectedChampionshipResults.set([]);
        return;
      }

      const targetId = this.resolvePreferredChampionshipId(championships, preferredChampionshipId);
      void this.selectChampionship(targetId);
    } catch (error) {
      this.championships.set([]);
      this.selectedChampionshipId.set(null);
      this.selectedChampionship.set(null);
      this.selectedChampionshipResults.set([]);
      this.listErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar los campeonatos en este momento.' }));
    } finally {
      this.isListLoading.set(false);
    }
  }

  protected async applyFilters(): Promise<void> {
    await this.loadChampionships(this.selectedChampionshipId());
  }

  protected async resetFilters(): Promise<void> {
    this.filterForm.reset({ query: '', activeState: 'ALL' });
    await this.loadChampionships(this.selectedChampionshipId());
  }

  protected async selectChampionship(championshipId: number): Promise<void> {
    this.selectedChampionshipId.set(championshipId);
    this.participationNoticeForm.reset({ notes: '' });
    this.latestParticipationNotice.set(null);

    await Promise.all([this.loadChampionshipDetail(championshipId), this.loadSelectedChampionshipResults(championshipId)]);
  }

  protected async createParticipationNotice(): Promise<void> {
    const championship = this.selectedChampionship();
    if (!championship || championship.currentMemberHasParticipationNotice || !championship.active) {
      return;
    }

    if (this.participationNoticeForm.invalid) {
      this.participationNoticeForm.markAllAsTouched();
      return;
    }

    this.isNoticeSubmitting.set(true);
    this.actionErrorMessage.set(null);
    this.successMessage.set(null);

    try {
      const response = await this.championshipService.createParticipationNotice(championship.id, {
        notes: this.participationNoticeForm.controls.notes.value.trim() || null
      });

      this.latestParticipationNotice.set(response);
      this.successMessage.set('El aviso de participación se envió correctamente.');
      await this.loadChampionshipDetail(championship.id);
    } catch (error) {
      this.actionErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede enviar el aviso de participación en este momento.' }));
    } finally {
      this.isNoticeSubmitting.set(false);
    }
  }

  protected isSelected(championshipId: number): boolean {
    return this.selectedChampionshipId() === championshipId;
  }

  private async loadChampionshipDetail(championshipId: number): Promise<void> {
    this.isDetailLoading.set(true);
    this.detailErrorMessage.set(null);

    try {
      this.selectedChampionship.set(await this.championshipService.getChampionship(championshipId));
    } catch (error) {
      this.selectedChampionship.set(null);
      this.detailErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede cargar el detalle del campeonato en este momento.' }));
    } finally {
      this.isDetailLoading.set(false);
    }
  }

  private async loadSelectedChampionshipResults(championshipId: number): Promise<void> {
    this.isResultsLoading.set(true);
    this.resultsErrorMessage.set(null);

    try {
      this.selectedChampionshipResults.set(await this.championshipService.listResults({ championshipId }));
    } catch (error) {
      this.selectedChampionshipResults.set([]);
      this.resultsErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar los resultados del campeonato en este momento.' }));
    } finally {
      this.isResultsLoading.set(false);
    }
  }

  private async loadMyResults(): Promise<void> {
    const memberId = this.member()?.id;
    if (!memberId) {
      return;
    }

    this.isMyResultsLoading.set(true);
    this.myResultsErrorMessage.set(null);

    try {
      this.myResults.set(await this.championshipService.listResults({ memberId }));
    } catch (error) {
      this.myResults.set([]);
      this.myResultsErrorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar tus resultados de campeonatos en este momento.' }));
    } finally {
      this.isMyResultsLoading.set(false);
    }
  }

  private resolvePreferredChampionshipId(
    championships: ChampionshipSummary[],
    preferredChampionshipId?: number | null
  ): number {
    const requestedId = preferredChampionshipId ?? this.selectedChampionshipId();

    if (requestedId && championships.some((championship) => championship.id === requestedId)) {
      return requestedId;
    }

    return championships[0].id;
  }

  private mapActiveState(activeState: 'ALL' | 'ACTIVE' | 'INACTIVE'): boolean | null {
    if (activeState === 'ACTIVE') {
      return true;
    }

    if (activeState === 'INACTIVE') {
      return false;
    }

    return null;
  }
}
