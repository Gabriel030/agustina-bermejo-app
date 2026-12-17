import { describe, expect, it } from 'vitest';
import { renderHook, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { usePendingApprovalsCount } from '@/features/workspace/hooks/usePendingApprovalsCount';

const API = 'http://localhost:8080';

function renderCountHook() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const wrapper = ({ children }) => <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>;
  return renderHook(() => usePendingApprovalsCount(), { wrapper });
}

describe('usePendingApprovalsCount', () => {
  it('returnsTheTotalOfTheSingleCountEndpoint', async () => {
    server.use(
      http.get(`${API}/approvals/pending-count`, () =>
        HttpResponse.json({ total: 9, graduations: 2, offerings: 1, evaluationConfigs: 3, exceptions: 1, gradePublications: 2, billingAuthorizations: 0 }),
      ),
    );

    const { result } = renderCountHook();

    await waitFor(() => expect(result.current).toBe(9));
  });

  it('asksOnlyOnceForEveryPendingTypeInsteadOfOneRequestPerListing', async () => {
    const requested = [];
    server.events.on('request:start', ({ request }) => requested.push(new URL(request.url).pathname));
    server.use(http.get(`${API}/approvals/pending-count`, () => HttpResponse.json({ total: 4, graduations: 4, offerings: 0, evaluationConfigs: 0, exceptions: 0, gradePublications: 0, billingAuthorizations: 0 })));

    const { result } = renderCountHook();

    await waitFor(() => expect(result.current).toBe(4));
    server.events.removeAllListeners();
    expect(requested).toEqual(['/approvals/pending-count']);
  });

  it('showsZeroWhileTheCountIsLoadingAndWhenTheRequestFails', async () => {
    server.use(http.get(`${API}/approvals/pending-count`, () => new HttpResponse(null, { status: 500 })));

    const { result } = renderCountHook();

    expect(result.current).toBe(0);
    await waitFor(() => expect(result.current).toBe(0));
  });
});
