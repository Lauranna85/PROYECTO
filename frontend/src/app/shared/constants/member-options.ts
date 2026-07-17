export const MEMBER_TYPE_OPTIONS = ['STUDENT', 'MONITOR'] as const;

export const BOW_TYPE_OPTIONS = ['RECURVE', 'TRADITIONAL', 'COMPOUND'] as const;

export const BOW_CATEGORY_OPTIONS = ['OLYMPIC', 'BAREBOW', 'TRADITIONAL', 'COMPOUND'] as const;

export type BowTypeOption = (typeof BOW_TYPE_OPTIONS)[number];

export type BowCategoryOption = (typeof BOW_CATEGORY_OPTIONS)[number];

const RECURVE_BOW_CATEGORY_OPTIONS = ['OLYMPIC', 'BAREBOW'] as const satisfies readonly BowCategoryOption[];

export function resolveBowCategoryOptions(bowType: string): readonly BowCategoryOption[] {
  switch (bowType) {
    case 'RECURVE':
      return RECURVE_BOW_CATEGORY_OPTIONS;
    case 'TRADITIONAL':
    case 'COMPOUND':
      return [bowType];
    default:
      return [];
  }
}

export function shouldShowBowCategoryChoice(bowType: string): boolean {
  return bowType === 'RECURVE';
}

export function normalizeBowCategorySelection(bowType: string, bowCategory: string): string {
  switch (bowType) {
    case 'RECURVE':
      return bowCategory === 'OLYMPIC' || bowCategory === 'BAREBOW' ? bowCategory : '';
    case 'TRADITIONAL':
    case 'COMPOUND':
      return bowType;
    default:
      return '';
  }
}

export const COMPETITION_CATEGORY_OPTIONS = [
  'U15',
  'U18',
  'U21',
  'SENIOR',
  'VETERAN_OVER_50',
] as const;

export type CompetitionCategoryOption = (typeof COMPETITION_CATEGORY_OPTIONS)[number];

export function normalizeCompetitionCategorySelection(category: string | null | undefined): string {
  switch (category) {
    case 'CADET':
      return 'U18';
    case 'NOVICE':
    case 'DISABLED':
      return '';
    default:
      return category ?? '';
  }
}
