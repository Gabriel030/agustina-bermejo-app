import { describe, expect, it } from 'vitest';
import { audienceLabelOf } from './newsItems';

describe('audienceLabelOf', () => {
  it('says all roles only when the audience is exactly the known ones', () => {
    expect(audienceLabelOf({ audience: ['ALUMNO', 'DOCENTE', 'PRECEPTOR'] })).toBe('Todos los roles');
  });

  it('flags roles without a known label instead of hiding them', () => {
    expect(audienceLabelOf({ audience: ['WORKSHOP_GUIDE'] })).toBe('Otros roles');
    expect(audienceLabelOf({ audience: ['ALUMNO', 'DOCENTE', 'WORKSHOP_GUIDE'] })).toBe('Alumnos, Docentes, Otros roles');
  });
});
