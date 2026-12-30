import { describe, expect, it, vi } from 'vitest';
import { QueryClientProvider } from '@tanstack/react-query';
import { renderHook, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { createQueryClient } from '@/api/queryClient';
import { buildReleases } from '@/features/release-notes/lib/releaseNotesParse';
import { useReleaseNotesBadge } from '@/features/release-notes/hooks/useReleaseNotesBadge';
import { releaseNotesSeenHandler } from '@/test/mocks/releaseNotesHandlers';

const FIXTURE_FILES = import.meta.glob('../lib/__fixtures__/**/*.md', { query: '?raw', import: 'default', eager: true });
const RELEASES = buildReleases(FIXTURE_FILES);
const API = 'http://localhost:8080';

const roles = { activeRole: 'DIRECTOR', roleBase: 'director' };
vi.mock('@/hooks/useActiveRole', () => ({ useActiveRole: () => roles }));

function renderBadge() {
  const client = createQueryClient();
  const wrapper = ({ children }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return renderHook(() => useReleaseNotesBadge({ releases: RELEASES }), { wrapper });
}

function setRole(activeRole) {
  roles.activeRole = activeRole;
  roles.roleBase = activeRole.toLowerCase();
}

describe('useReleaseNotesBadge', () => {
  it('givenAStaffRoleWithUnseenNotes_whenLoaded_thenItCanSeeAndHasUnseen', async () => {
    setRole('DOCENTE');
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: [] })), releaseNotesSeenHandler(54));
    const { result } = renderBadge();

    await waitFor(() => expect(result.current.hasUnseen).toBe(true));
    expect(result.current.canSee).toBe(true);
  });

  it('givenAllSeen_whenLoaded_thenThereIsNoUnseen', async () => {
    setRole('DOCENTE');
    server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: [] })), releaseNotesSeenHandler(55));
    const { result } = renderBadge();

    await waitFor(() => expect(result.current.canSee).toBe(true));
    await waitFor(() => expect(result.current.hasUnseen).toBe(false));
  });

  it('givenAStudent_whenRendered_thenItCannotSeeAndNeverAsksTheServer', async () => {
    setRole('ALUMNO');
    let calls = 0;
    server.use(http.get(`${API}/me/release-notes/seen`, () => {
      calls += 1;
      return HttpResponse.json({ lastSeenRelease: null });
    }));
    const { result } = renderBadge();

    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(result.current).toEqual({ canSee: false, hasUnseen: false });
    expect(calls).toBe(0);
  });
});
