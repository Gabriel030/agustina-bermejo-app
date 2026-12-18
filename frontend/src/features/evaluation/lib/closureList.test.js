import { describe, expect, it } from 'vitest';
import { closureBackTarget, closureColumnOfSort, closureListQuery, closureSheetLinkLabel } from './closureList';

describe('closureSheetLinkLabel', () => {
  it('opensTheReportForClosedClosuresAndTheSheetOtherwise', () => {
    const base = { subjectName: 'Álgebra I', sectionName: 'Comisión A' };
    expect(closureSheetLinkLabel({ ...base, status: 'CLOSED' })).toBe('Abrir acta de Álgebra I, Comisión A');
    expect(closureSheetLinkLabel({ ...base, status: 'REOPENED' })).toBe('Abrir planilla de Álgebra I, Comisión A');
  });
});

describe('closureBackTarget', () => {
  it('returnsToTheListWithItsFiltersWhenComingFromIt', () => {
    expect(closureBackTarget('director', '/director/cierres-de-comision?status=CLOSED')).toEqual({
      to: '/director/cierres-de-comision?status=CLOSED',
      label: 'Volver a Cierres de comisión',
    });
  });

  it('returnsToTheSectionWhenComingFromTheRoster', () => {
    const from = '/preceptor/oferta-academica/ciclos/3/comisiones/9/inscriptos';
    expect(closureBackTarget('preceptor', from)).toEqual({ to: from, label: 'Volver a la comisión' });
  });

  it('fallsBackToTheClosuresListForStaffWithoutOrigin', () => {
    expect(closureBackTarget('administrativo')).toEqual({ to: '/administrativo/cierres-de-comision', label: 'Volver a Cierres de comisión' });
  });

  it('fallsBackToTheOfferForPreceptorWithoutOrigin', () => {
    expect(closureBackTarget('preceptor')).toEqual({ to: '/preceptor/oferta-academica', label: 'Volver a Oferta académica' });
  });
});

describe('closureListQuery sort', () => {
  it('adds the sort and the direction only when a sort is chosen', () => {
    expect(closureListQuery({ page: 1 })).toBe('page=0&size=10');
    expect(closureListQuery({ sort: 'TERM', descending: false, page: 1 })).toBe('sort=TERM&page=0&size=10');
    expect(closureListQuery({ sort: 'STATUS', descending: true, page: 2 })).toBe('sort=STATUS&descending=true&page=1&size=10');
  });

  it('maps each sortable column to its backend sort and back', () => {
    expect(closureColumnOfSort('INSTRUCTOR')).toBe('instructor');
    expect(closureColumnOfSort('NOPE')).toBeNull();
  });
});
