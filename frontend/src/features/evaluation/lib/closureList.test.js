import { describe, expect, it } from 'vitest';
import { closureBackTarget, closureSheetLinkLabel, relativeStatusDate } from './closureList';

const NOW = new Date(2026, 11, 2, 12, 0, 0);

describe('relativeStatusDate', () => {
  it('returnsNullWhenThereIsNoDate', () => {
    expect(relativeStatusDate(null, NOW)).toBeNull();
  });

  it.each([
    ['2026-12-02T08:30:00', 'hoy'],
    ['2026-12-01T23:50:00', 'ayer'],
    ['2026-11-30T10:00:00', 'hace 2 días'],
    ['2026-11-02T10:00:00', 'hace 30 días'],
  ])('describes %s as %s', (iso, text) => {
    expect(relativeStatusDate(iso, NOW).text).toBe(text);
  });

  it('switchesToTheShortDateAfterThirtyDays', () => {
    expect(relativeStatusDate('2026-11-01T10:00:00', NOW).text).toMatch(/1 de nov/);
  });

  it('keepsTheFullDateAndTimeForTheTitle', () => {
    expect(relativeStatusDate('2026-11-30T10:05:00', NOW).fullDate).toBe('30 de noviembre de 2026 a las 10:05 h');
  });

  it('treatsAFutureDateAsToday', () => {
    expect(relativeStatusDate('2026-12-05T10:00:00', NOW).text).toBe('hoy');
  });
});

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
