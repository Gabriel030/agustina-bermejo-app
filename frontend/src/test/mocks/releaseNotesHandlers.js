import { http, HttpResponse } from 'msw';
import { errorBody } from '@/test/fixtures/errors';

const API = 'http://localhost:8080';

const SEEN = `${API}/me/release-notes/seen`;

export const lastSeenRelease = (overrides = {}) => ({ lastSeenRelease: null, ...overrides });

export const releaseNotesSeenNeverHandler = http.get(SEEN, () => HttpResponse.json(lastSeenRelease()));

export const releaseNotesSeenHandler = (release) => http.get(SEEN, () => HttpResponse.json(lastSeenRelease({ lastSeenRelease: release })));

export const releaseNotesSeenErrorHandler = http.get(SEEN, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }));

export const releaseNotesSeenRoleNotHeldHandler = http.get(SEEN, () => HttpResponse.json(errorBody('RELEASE_NOTE_ROLE_NOT_HELD'), { status: 400 }));

export const markReleaseSeenHandler = http.put(SEEN, () => new HttpResponse(null, { status: 204 }));

export const markReleaseSeenFailureHandler = http.put(SEEN, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }));

export const releaseNotesHandlers = [releaseNotesSeenNeverHandler, markReleaseSeenHandler];
