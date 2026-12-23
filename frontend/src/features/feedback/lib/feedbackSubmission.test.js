import { describe, expect, it } from 'vitest';
import { buildFeedbackMeta, fieldErrorsFromSubmitError, validateFeedbackText } from './feedbackSubmission';

const context = {
  viewport: { width: 1280, height: 720 },
  devicePixelRatio: 1.5,
  pwa: false,
  theme: 'dark',
  online: true,
  browser: { family: 'Chrome', majorVersion: '120' },
};

const screen = { pattern: '/docente/notas', name: 'Notas de la comisión' };

describe('feedbackSubmission', () => {
  it('validateFeedbackTextRequiresThreeLettersInTitleAndTenInDetail', () => {
    expect(validateFeedbackText({ title: ' ab ', detail: 'diez letras' })).toEqual({
      title: 'Escribí un título de al menos 3 letras.',
    });
    expect(validateFeedbackText({ title: 'abc', detail: 'nueve_ltr' })).toEqual({
      detail: 'Contanos un poco más: al menos 10 letras.',
    });
  });

  it('buildFeedbackMetaOmitsScreenFieldsWhenNotAboutScreen', () => {
    const meta = buildFeedbackMeta({
      title: ' Título ',
      detail: ' Detalle del problema ',
      activeRole: 'DOCENTE',
      aboutScreen: false,
      screen,
      context,
      appVersion: '53.0.1',
    });
    expect(meta).toMatchObject({ title: 'Título', detail: 'Detalle del problema', activeRole: 'DOCENTE', aboutScreen: false });
    expect(meta).not.toHaveProperty('screenPattern');
    expect(meta).not.toHaveProperty('screenName');
  });

  it('buildFeedbackMetaSendsPatternAndNameWhenAboutScreen', () => {
    const meta = buildFeedbackMeta({
      title: 'Título',
      detail: 'Detalle del problema',
      activeRole: 'DOCENTE',
      aboutScreen: true,
      screen,
      context,
      appVersion: '53.0.1',
    });
    expect(meta).toMatchObject({ screenPattern: '/docente/notas', screenName: 'Notas de la comisión' });
  });

  it('buildFeedbackMetaMapsClientContextToTheContractShape', () => {
    const meta = buildFeedbackMeta({
      title: 'Título',
      detail: 'Detalle del problema',
      activeRole: 'DOCENTE',
      aboutScreen: false,
      screen,
      context,
      appVersion: '53.0.1',
    });
    expect(meta.clientContext).toEqual({
      appVersion: '53.0.1',
      browser: 'Chrome 120',
      dpr: 2,
      online: true,
      pwa: false,
      theme: 'dark',
      viewport: '1280x720',
    });
  });

  it('fieldErrorsFromSubmitErrorMapsOnlyInvalidTitleAndDetail', () => {
    const error = { code: 'FEEDBACK_INVALID', violations: [{ field: 'title' }, { field: 'images' }] };
    expect(fieldErrorsFromSubmitError(error)).toEqual({ title: 'Escribí un título de al menos 3 letras.' });
  });

  it('fieldErrorsFromSubmitErrorIgnoresOtherCodes', () => {
    expect(fieldErrorsFromSubmitError({ code: 'FEEDBACK_RATE_LIMITED', violations: [{ field: 'title' }] })).toEqual({});
  });
});
