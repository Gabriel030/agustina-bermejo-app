import { describe, expect, it } from 'vitest';
import { QueryClientProvider } from '@tanstack/react-query';
import { act, renderHook, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { createQueryClient } from '@/api/queryClient';
import { useReleaseNotesSeen } from '@/features/release-notes/hooks/useReleaseNotesSeen';
import {
  markReleaseSeenFailureHandler,
  releaseNotesSeenErrorHandler,
  releaseNotesSeenHandler,
} from '@/test/mocks/releaseNotesHandlers';

const API = 'http://localhost:8080';

function renderSeen(role = 'DIRECTOR') {
  const client = createQueryClient();
  const wrapper = ({ children }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return renderHook(() => useReleaseNotesSeen(role), { wrapper });
}

describe('useReleaseNotesSeen', () => {
  it('givenNeverSeen_whenLoaded_thenLastSeenReleaseIsNull', async () => {
    const { result } = renderSeen();

    await waitFor(() => expect(result.current.isLoaded).toBe(true));
    expect(result.current.lastSeenRelease).toBeNull();
  });

  it('givenLastSeen54_whenLoaded_thenItIsExposed', async () => {
    server.use(releaseNotesSeenHandler(54));
    const { result } = renderSeen();

    await waitFor(() => expect(result.current.isLoaded).toBe(true));
    expect(result.current.lastSeenRelease).toBe(54);
  });

  it('givenARole_whenLoaded_thenTheRoleTravelsAsQueryParameter', async () => {
    let requestedRole = null;
    server.use(
      http.get(`${API}/me/release-notes/seen`, ({ request }) => {
        requestedRole = new URL(request.url).searchParams.get('role');
        return HttpResponse.json({ lastSeenRelease: null });
      }),
    );
    const { result } = renderSeen('DOCENTE');

    await waitFor(() => expect(result.current.isLoaded).toBe(true));
    expect(requestedRole).toBe('DOCENTE');
  });

  it('givenMarkSeen_whenItSucceeds_thenSendsRoleAndReleaseAndUpdatesTheLastSeen', async () => {
    let sentBody = null;
    server.use(
      http.put(`${API}/me/release-notes/seen`, async ({ request }) => {
        sentBody = await request.json();
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const { result } = renderSeen();
    await waitFor(() => expect(result.current.isLoaded).toBe(true));

    await act(() => result.current.markSeen(56));

    expect(sentBody).toEqual({ role: 'DIRECTOR', release: 56 });
    await waitFor(() => expect(result.current.lastSeenRelease).toBe(56));
  });

  it('givenMarkSeen_whenItFails_thenItDoesNotThrowAndKeepsTheLastSeen', async () => {
    server.use(markReleaseSeenFailureHandler);
    const { result } = renderSeen();
    await waitFor(() => expect(result.current.isLoaded).toBe(true));

    await expect(act(() => result.current.markSeen(56))).resolves.not.toThrow();

    expect(result.current.lastSeenRelease).toBeNull();
  });

it('givenTheFirstMarkAttemptFails_whenItRetries_thenTheSecondOneStoresTheRelease', async () => {
  let attempts = 0;
  server.use(
    http.put(`${API}/me/release-notes/seen`, () => {
      attempts += 1;
      return attempts === 1 ? new HttpResponse(null, { status: 500 }) : new HttpResponse(null, { status: 204 });
    }),
  );
  const { result } = renderSeen();
  await waitFor(() => expect(result.current.isLoaded).toBe(true));

  await act(() => result.current.markSeen(56));

  expect(attempts).toBe(2);
  await waitFor(() => expect(result.current.lastSeenRelease).toBe(56));
});

  it('givenTheReadFails_whenLoaded_thenItIsNotLoadedAndReportsTheError', async () => {
    server.use(releaseNotesSeenErrorHandler);
    const { result } = renderSeen();

    await waitFor(() => expect(result.current.isError).toBe(true));
    expect(result.current.isLoaded).toBe(false);
  });

  it('givenNoRole_whenRendered_thenNothingIsRequested', async () => {
    const { result } = renderSeen(null);

    expect(result.current.isLoaded).toBe(false);
    expect(result.current.isError).toBe(false);
  });
});
