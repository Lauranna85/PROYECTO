export function formatFataSourceLabel(sourceCode: string): string {
  return SOURCE_LABELS[sourceCode] ?? sourceCode.replace(/^FATA_/, '').replaceAll('_', ' ');
}

const SOURCE_LABELS: Record<string, string> = {
  FATA_SALA_2025_2026: 'Sala 2025-2026',
  FATA_AIRE_LIBRE_2026: 'Aire libre 2026',
  FATA_AIRE_LIBRE_2024_2025: 'Aire libre 2024-2025'
};
