export type ChampionshipModality = 'TARGET' | 'THREE_D';

export type ChampionshipEnvironmentType = 'INDOOR' | 'OUTDOOR';

export interface ChampionshipSummary {
  id: number;
  name: string;
  modality: ChampionshipModality;
  environmentType: ChampionshipEnvironmentType;
  location: string;
  startDate: string;
  endDate: string;
  active: boolean;
}

export interface ChampionshipDetail extends ChampionshipSummary {
  sourceType: string;
  externalUrl: string | null;
  participationNoticeCount: number;
  currentMemberHasParticipationNotice: boolean;
  currentMemberParticipationNoticeId: number | null;
}

export interface ChampionshipResult {
  resultId: number;
  championshipId: number;
  championshipName: string;
  memberId: number;
  memberFullName: string;
  rankingPosition: number;
  score: number;
  wonChampionship: boolean;
  notes: string | null;
}

export interface ChampionshipParticipationNoticeRequest {
  notes: string | null;
}

export interface ChampionshipParticipationNoticeResponse {
  noticeId: number;
  championshipId: number;
  memberId: number;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateChampionshipRequest {
  name: string;
  modality: ChampionshipModality;
  environmentType: ChampionshipEnvironmentType;
  location: string;
  startDate: string;
  endDate: string;
  externalUrl: string | null;
  active: boolean;
}

export interface AdminChampionshipResponse {
  id: number;
  name: string;
  modality: ChampionshipModality;
  environmentType: ChampionshipEnvironmentType;
  location: string;
  startDate: string;
  endDate: string;
  sourceType: string;
  externalUrl: string | null;
  active: boolean;
}

export interface UpsertChampionshipResultRequest {
  rankingPosition: number;
  score: number;
  wonChampionship: boolean;
  notes: string | null;
}

export interface ChampionshipListFilters {
  q?: string | null;
  active?: boolean | null;
}

export interface ChampionshipResultFilters {
  championshipId?: number | null;
  memberId?: number | null;
}
