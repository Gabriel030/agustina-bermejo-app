import { describe, expect, it } from 'vitest';
import { modeFor, moduleLabel } from '@/features/permissions/lib/permissionGrid';

describe('moduleLabel', () => {
  it('translates every catalog module to Spanish', () => {
    expect(moduleLabel('dataimport')).toBe('Importación de datos');
    expect(moduleLabel('audit')).toBe('Auditoría');
    expect(moduleLabel('certificate')).toBe('Certificados de egreso');
    expect(moduleLabel('billing')).toBe('Facturación y cobranza');
    expect(moduleLabel('academicstructure')).toBe('Estructura académica');
    expect(moduleLabel('enrollment')).toBe('Inscripciones');
    expect(moduleLabel('graduation')).toBe('Egreso');
    expect(moduleLabel('notification')).toBe('Notificaciones');
    expect(moduleLabel('platform')).toBe('Configuración del instituto');
    expect(moduleLabel('evaluation')).toBe('Evaluación');
  });

  it('does not keep a label for the retired academic module', () => {
    expect(moduleLabel('academic')).toBe('Academic');
  });

  it('capitalizes an unknown module as a fallback', () => {
    expect(moduleLabel('some_module')).toBe('Some module');
  });
});

describe('modeFor', () => {
  it('defaults to ENFORCE when the role and module have no stored mode', () => {
    expect(modeFor({ modes: [] }, 'DOCENTE', 'announcement')).toBe('ENFORCE');
  });

  it('returns the stored mode when there is one', () => {
    const grid = { modes: [{ role: 'DOCENTE', module: 'announcement', mode: 'SHADOW' }] };
    expect(modeFor(grid, 'DOCENTE', 'announcement')).toBe('SHADOW');
    expect(modeFor(grid, 'DOCENTE', 'billing')).toBe('ENFORCE');
  });
});
