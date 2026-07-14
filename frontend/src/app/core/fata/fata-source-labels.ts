interface FataSourceLabelInput {
  sourceCode: string;
  sourceName?: string | null;
  seasonLabel?: string | null;
}

export function formatFataSourceLabel(source: string | FataSourceLabelInput): string {
  if (typeof source === 'string') {
    return SOURCE_LABELS[source] ?? source.replace(/^FATA_/, '').replaceAll('_', ' ');
  }

  const label = [source.sourceName?.trim(), source.seasonLabel?.trim()].filter(Boolean).join(' ');
  return label || formatFataSourceLabel(source.sourceCode);
}

const SOURCE_LABELS: Record<string, string> = {
  FATA_SALA_2025_2026: 'Sala 2025-2026',
  FATA_AIRE_LIBRE_2026: 'Aire libre 2026',
  FATA_AIRE_LIBRE_2024_2025: 'Aire libre 2024-2025'
};
