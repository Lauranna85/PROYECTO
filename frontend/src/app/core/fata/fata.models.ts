export interface FataSourceSummary {
  sourceCode: string;
  sourceName: string;
  seasonLabel: string;
  competitionType: string;
  sourceUrl: string;
  active: boolean;
  syncSupported: boolean;
  latestSyncRunId: number | null;
  latestSyncStatus: string | null;
  latestSyncStartedAt: string | null;
  latestSyncFinishedAt: string | null;
  latestSuccessfulSyncFinishedAt: string | null;
  latestSnapshotFetchedAt: string | null;
  latestEntryCount: number | null;
  latestSyncErrorMessage: string | null;
}

export interface FataRankingEntry {
  rankingPosition: number | null;
  athleteName: string;
  clubName: string | null;
  points: number | null;
}

export interface FataRankingGroup {
  category: string | null;
  bowType: string | null;
  competitionCategory: string | null;
  entries: FataRankingEntry[];
}

export interface FataLatestRanking {
  sourceCode: string;
  sourceUrl: string;
  rankingDate: string | null;
  fetchedAt: string | null;
  totalEntries: number;
  groups: FataRankingGroup[];
}
