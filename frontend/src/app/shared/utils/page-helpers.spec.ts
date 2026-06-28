import { formatEnum } from './page-helpers';

describe('page helpers', () => {
  it('translates imported enum values to Spanish', () => {
    expect(formatEnum('IMPORTED')).toBe('Importado');
  });

  it('translates direct reservation request types to Spanish', () => {
    expect(formatEnum('MONITOR_DIRECT')).toBe('Creada por monitor');
    expect(formatEnum('ADMIN_DIRECT')).toBe('Creada por administrador');
  });

  it('keeps humanized fallback for unknown enum values', () => {
    expect(formatEnum('SOME_FUTURE_VALUE')).toBe('Some Future Value');
  });
});
