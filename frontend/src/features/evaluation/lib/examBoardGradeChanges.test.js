import { describe, expect, it } from 'vitest';
import { boardCorrections, correctionOutcomeMessage, describeGradeChange, pendingGradeChanges, registrationChanges } from './examBoardGradeChanges';

const change = (extra = {}) => ({ id: 1, registrationId: 5, studentName: 'Julián Ortega', field: 'FINAL', previousScore: 3, newScore: 4, status: 'APPLIED', ...extra });

describe('examBoardGradeChanges', () => {
  it('describes a load, a correction and a cleared grade', () => {
    expect(describeGradeChange(change({ previousScore: null, newScore: 3 }))).toBe('Final cargada: 3');
    expect(describeGradeChange(change({ field: 'ORAL', previousScore: 6, newScore: 7.5 }))).toBe('Oral de 6 a 7,5');
    expect(describeGradeChange(change({ field: 'WRITTEN', previousScore: 6, newScore: null }))).toBe('Escrita quitada (era 6)');
  });

  it('keeps corrections and anything not applied yet, and drops plain loads', () => {
    const load = change({ id: 1, previousScore: null });
    const correction = change({ id: 2 });
    const pendingLoad = change({ id: 3, previousScore: null, status: 'PENDING_AUTHORIZATION' });
    const rejected = change({ id: 4, previousScore: null, status: 'REJECTED' });
    expect(boardCorrections([load, correction, pendingLoad, rejected]).map((item) => item.id)).toEqual([2, 3, 4]);
  });

  it('filters by registration and by pending status', () => {
    const items = [change({ id: 1 }), change({ id: 2, registrationId: 6, status: 'PENDING_AUTHORIZATION' })];
    expect(registrationChanges(items, 6).map((item) => item.id)).toEqual([2]);
    expect(pendingGradeChanges(items).map((item) => item.id)).toEqual([2]);
  });

  it('words the outcome of a correction by its status', () => {
    expect(correctionOutcomeMessage(change(), 'Ana')).toBe('Se corrigió la nota de Ana. El cambio quedó en el historial.');
    expect(correctionOutcomeMessage(change({ status: 'PENDING_AUTHORIZATION' }), 'Ana')).toContain('pendiente de autorizar');
  });
});
