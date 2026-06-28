import { Component, OnInit, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import {
  AdminChampionshipResponse,
  ChampionshipEnvironmentType,
  ChampionshipModality,
  ChampionshipResult,
  ChampionshipSummary
} from '../../../core/championships/championship.models';
import { ChampionshipService } from '../../../core/championships/championship.service';
import { formatDate, formatEnum, resolveErrorMessage } from '../../../shared/utils/page-helpers';
import { SectionCardComponent } from '../../../shared/ui/section-card.component';

interface CreateChampionshipForm {
  name: FormControl<string>;
  modality: FormControl<ChampionshipModality>;
  environmentType: FormControl<ChampionshipEnvironmentType>;
  location: FormControl<string>;
  startDate: FormControl<string>;
  endDate: FormControl<string>;
  externalUrl: FormControl<string>;
  active: FormControl<boolean>;
}

interface UpsertResultForm {
  championshipId: FormControl<string>;
  memberId: FormControl<string>;
  rankingPosition: FormControl<string>;
  score: FormControl<string>;
  wonChampionship: FormControl<boolean>;
  notes: FormControl<string>;
}

@Component({
  selector: 'app-admin-championships-page',
  imports: [ReactiveFormsModule, RouterLink, SectionCardComponent],
  templateUrl: './admin-championships-page.component.html',
  styleUrl: './admin-championships-page.component.scss'
})
export class AdminChampionshipsPageComponent implements OnInit {
  private readonly championshipService = inject(ChampionshipService);

  protected readonly championships = signal<ChampionshipSummary[]>([]);
  protected readonly latestCreatedChampionship = signal<AdminChampionshipResponse | null>(null);
  protected readonly latestUpsertedResult = signal<ChampionshipResult | null>(null);
  protected readonly isListLoading = signal(false);
  protected readonly isCreateSubmitting = signal(false);
  protected readonly isResultSubmitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly modalityOptions: ChampionshipModality[] = ['TARGET', 'THREE_D'];
  protected readonly environmentOptions: ChampionshipEnvironmentType[] = ['INDOOR', 'OUTDOOR'];
  protected readonly formatDate = formatDate;
  protected readonly formatEnum = formatEnum;
  protected readonly createChampionshipForm = new FormGroup<CreateChampionshipForm>({
    name: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(150)] }),
    modality: new FormControl<ChampionshipModality>('TARGET', { nonNullable: true, validators: [Validators.required] }),
    environmentType: new FormControl<ChampionshipEnvironmentType>('OUTDOOR', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    location: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(150)] }),
    startDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    endDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    externalUrl: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(512)] }),
    active: new FormControl(true, { nonNullable: true })
  });
  protected readonly upsertResultForm = new FormGroup<UpsertResultForm>({
    championshipId: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern('^[1-9]\\d*$')] }),
    memberId: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern('^[1-9]\\d*$')] }),
    rankingPosition: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern('^[1-9]\\d*$')] }),
    score: new FormControl('0', { nonNullable: true, validators: [Validators.required, Validators.pattern('^\\d+$')] }),
    wonChampionship: new FormControl(false, { nonNullable: true }),
    notes: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(1000)] })
  });

  ngOnInit(): void {
    void this.loadChampionships();
  }

  protected async loadChampionships(preferredChampionshipId?: number): Promise<void> {
    this.isListLoading.set(true);
    this.errorMessage.set(null);

    try {
      const championships = await this.championshipService.listChampionships();
      this.championships.set(championships);

      const selectedId = preferredChampionshipId ?? championships[0]?.id;
      this.upsertResultForm.controls.championshipId.setValue(selectedId ? String(selectedId) : '');
    } catch (error) {
      this.championships.set([]);
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se pueden cargar los campeonatos en este momento.' }));
    } finally {
      this.isListLoading.set(false);
    }
  }

  protected prefillChampionship(championshipId: number): void {
    this.upsertResultForm.controls.championshipId.setValue(String(championshipId));
    this.successMessage.set(null);
    this.errorMessage.set(null);
  }

  protected async createChampionship(): Promise<void> {
    if (this.createChampionshipForm.invalid) {
      this.createChampionshipForm.markAllAsTouched();
      return;
    }

    this.isCreateSubmitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    try {
      const value = this.createChampionshipForm.getRawValue();
      const response = await this.championshipService.createChampionship({
        name: value.name.trim(),
        modality: value.modality,
        environmentType: value.environmentType,
        location: value.location.trim(),
        startDate: value.startDate,
        endDate: value.endDate,
        externalUrl: value.externalUrl.trim() || null,
        active: value.active
      });

      this.latestCreatedChampionship.set(response);
      this.latestUpsertedResult.set(null);
      this.successMessage.set('El campeonato se creó correctamente.');
      this.createChampionshipForm.reset({
        name: '',
        modality: 'TARGET',
        environmentType: 'OUTDOOR',
        location: '',
        startDate: '',
        endDate: '',
        externalUrl: '',
        active: true
      });
      await this.loadChampionships(response.id);
    } catch (error) {
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede crear el campeonato en este momento.' }));
    } finally {
      this.isCreateSubmitting.set(false);
    }
  }

  protected async upsertResult(): Promise<void> {
    if (this.upsertResultForm.invalid) {
      this.upsertResultForm.markAllAsTouched();
      return;
    }

    this.isResultSubmitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    try {
      const value = this.upsertResultForm.getRawValue();
      const championshipId = Number(value.championshipId);
      const memberId = Number(value.memberId);
      const response = await this.championshipService.upsertResult(championshipId, memberId, {
        rankingPosition: Number(value.rankingPosition),
        score: Number(value.score),
        wonChampionship: value.wonChampionship,
        notes: value.notes.trim() || null
      });

      this.latestUpsertedResult.set(response);
      this.latestCreatedChampionship.set(null);
      this.successMessage.set('El resultado del campeonato se guardó correctamente.');
    } catch (error) {
      this.errorMessage.set(resolveErrorMessage(error, { fallback: 'No se puede guardar el resultado del campeonato en este momento.' }));
    } finally {
      this.isResultSubmitting.set(false);
    }
  }
}
