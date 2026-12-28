import { beforeEach, describe, expect, it, vi } from 'vitest';
import { act, renderHook } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { annualDiscountDefinition, annualSettingsVersion } from '@/test/fixtures/annualUpfrontConfiguration';
import { annualBaselineOf, toAnnualForm } from '@/features/academic-structure/lib/annualUpfrontConfiguration';
import { useSaveAnnualUpfrontChanges } from './useAnnualUpfrontConfiguration';

vi.mock('@/api/client', () => ({ apiFetch: vi.fn() }));

const TODAY = '2026-12-23';

function wrapper({ children }) {
  const client = new QueryClient({ defaultOptions: { mutations: { retry: false } } });
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
}

function baselineFor() {
  return annualBaselineOf({ definitions: [annualDiscountDefinition()], versions: [annualSettingsVersion()], programId: 12 });
}

function saveWith(form) {
  const { result } = renderHook(() => useSaveAnnualUpfrontChanges(), { wrapper });
  const baseline = baselineFor();
  return act(() =>
    result.current.mutateAsync({ programId: 12, termId: 7, baseline, form: { ...toAnnualForm(baseline), ...form }, reason: 'Mejora de la oferta', today: TODAY }),
  );
}

describe('useSaveAnnualUpfrontChanges', () => {
  beforeEach(() => {
    apiFetch.mockReset();
    apiFetch.mockResolvedValue({});
  });

  it('given a changed percent, when saving, then replaces the definition with the rate sent as ratePercent and the close reason', async () => {
    await saveWith({ percent: '14' });

    expect(apiFetch).toHaveBeenCalledTimes(1);
    const [path, options] = apiFetch.mock.calls[0];
    expect(path).toBe('/discount-definitions/21/annual-upfront-replacement');
    expect(options.method).toBe('POST');
    expect(JSON.parse(options.body)).toMatchObject({
      closeReason: 'Mejora de la oferta',
      replacement: { calculation: { type: 'PROPORTIONAL', ratePercent: 14 }, availableFrom: TODAY, programId: 12, priority: 1 },
    });
  });

  it('given a changed percent and terms text, when saving, then sends the terms with the replacement', async () => {
    const termsText = 'a'.repeat(50);
    await saveWith({ percent: '14', termsText });

    expect(JSON.parse(apiFetch.mock.calls[0][1].body)).toMatchObject({ termsText });
  });

  it('given a changed percent and no terms text, when saving, then the replacement has no termsText', async () => {
    await saveWith({ percent: '14' });

    expect(JSON.parse(apiFetch.mock.calls[0][1].body)).not.toHaveProperty('termsText');
  });

  it('given the annual upfront switched off, when saving, then closes the definition with the reason', async () => {
    await saveWith({ enabled: false });

    expect(apiFetch).toHaveBeenCalledTimes(1);
    expect(apiFetch).toHaveBeenCalledWith(
      '/discount-definitions/21/closure',
      expect.objectContaining({ method: 'POST', body: JSON.stringify({ reason: 'Mejora de la oferta' }) }),
    );
  });

  it('given a new deadline and a new percent, when saving, then proposes the deadline before replacing the definition', async () => {
    await saveWith({ deadline: '2027-03-15', percent: '14' });

    const paths = apiFetch.mock.calls.map(([path]) => path);
    expect(paths).toEqual([
      '/billing-configuration/ANNUAL_UPFRONT/programs/12/terms/7/changes',
      '/discount-definitions/21/annual-upfront-replacement',
    ]);
    expect(JSON.parse(apiFetch.mock.calls[0][1].body)).toEqual({
      changeReason: 'Mejora de la oferta',
      effectiveFrom: TODAY,
      values: { requestDeadline: '2027-03-15', paymentDeadlineHours: 72 },
    });
  });
});
