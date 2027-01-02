import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { registerRoleLabels } from '@/lib/activeRole';
import { QueryClientContext } from '@tanstack/react-query';
import {
  apiFetch,
  holdRequestsForLock,
  lockSessionOnServer,
  rejectHeldRequests,
  releaseHeldRequests,
  resetCircuits,
  setAccessToken,
  setOfflineSessionMode,
  setSessionExpiredHandler,
  setSessionLockedHandler,
} from '@/api/client';
import {
  RELOCK_HEARTBEAT_MS,
  confirmRelockTab,
  forgetRelock,
  hasTabMarker,
  isHiddenTooLong,
  isRelockDue,
  isRelockMarkedLocked,
  markRelockLocked,
  readRelockProfile,
  rememberRelockProfile,
  touchRelockSeen,
} from '@/lib/sessionRelock';
import { clearSessionHint, hasSessionHint, markSessionActive, readLegacyRefreshToken, sessionRefreshRequest } from '@/api/sessionHint';
import { myModulesQuery } from '@/hooks/useMyModules';
import { pendingLegalAcceptancesQuery } from '@/features/identity/hooks/useLegal';
import { claimOfflineCache, purgeOfflineData, readOfflineProfile, storeOfflineProfile } from '@/api/offlinePersistence';
import { recordPasswordLogin } from '@/lib/passkeyDevice';
import { clearLegalNoticeDismissal } from '@/lib/legalNoticeDismissal';

const AuthContext = createContext(null);

const RESTORE_RETRY_DELAYS_MS = [2000, 5000, 15000, 30000, 60000];

function isSessionRejected(error) {
  return error?.status === 401 || error?.status === 403 || error?.name === 'AuthError';
}

const RELOCK_CHANNEL = 'session-relock';

function broadcastRelock(message) {
  if (typeof BroadcastChannel === 'undefined') return;
  const channel = new BroadcastChannel(RELOCK_CHANNEL);
  channel.postMessage(message);
  channel.close();
}

function applyRelockSetting(enabled, perfil) {
  if (!enabled) {
    forgetRelock();
    return;
  }
  rememberRelockProfile(perfil);
  confirmRelockTab();
}

let storedSessionRestoration = null;

export function restoreStoredSession(onTokensReady) {
  if (!storedSessionRestoration) {
    storedSessionRestoration = loadStoredSession(onTokensReady).finally(() => {
      storedSessionRestoration = null;
    });
  }
  return storedSessionRestoration;
}

async function loadStoredSession(onTokensReady) {
  if (!hasSessionHint()) return null;
  const tokens = await apiFetch('/auth/refresh', sessionRefreshRequest());
  if (tokens.relockEnabled && !hasTabMarker()) {
    throw Object.assign(new Error('SESSION_LOCKED'), { status: 423 });
  }
  setAccessToken(tokens.accessToken);
  markSessionActive();
  setOfflineSessionMode(false);
  onTokensReady?.();
  const perfil = await apiFetch('/me');
  applyRelockSetting(tokens.relockEnabled, perfil);
  return perfil;
}

export function AuthProvider({ children }) {
  const [usuario, setUsuario] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [loggedOut, setLoggedOut] = useState(false);
  const [sessionExpired, setSessionExpired] = useState(false);
  const [sessionPending, setSessionPending] = useState(false);
  const [restoreAttempts, setRestoreAttempts] = useState(0);
  const [offlineProfile, setOfflineProfile] = useState(null);
  const [lock, setLock] = useState(() => (hasSessionHint() && isRelockDue() ? 'cold' : null));
  const queryClient = useContext(QueryClientContext);

  const limpiarSesion = useCallback(() => {
    setAccessToken(null);
    clearSessionHint();
    setUsuario(null);
    setOfflineProfile(null);
    setOfflineSessionMode(false);
    purgeOfflineData(queryClient);
    forgetRelock();
    rejectHeldRequests();
    setLock(null);
  }, [queryClient]);

  const prefetchBootstrapQueries = useCallback(() => {
    queryClient?.prefetchQuery(pendingLegalAcceptancesQuery);
    queryClient?.prefetchQuery(myModulesQuery);
  }, [queryClient]);

  const beginSession = useCallback(
    async (tokens) => {
      await purgeOfflineData(queryClient);
      setOfflineSessionMode(false);
      setAccessToken(tokens.accessToken);
      markSessionActive();
      prefetchBootstrapQueries();
      const perfil = await apiFetch('/me');
      await claimOfflineCache(perfil.id, queryClient);
      await storeOfflineProfile(perfil);
      queryClient?.setQueryData(['me'], perfil);
      applyRelockSetting(tokens.relockEnabled, perfil);
      setUsuario(perfil);
      setLoggedOut(false);
      setSessionExpired(false);
      return perfil;
    },
    [queryClient, prefetchBootstrapQueries],
  );

  const expireSession = useCallback(() => {
    setSessionExpired(true);
    limpiarSesion();
  }, [limpiarSesion]);

  useEffect(() => {
    setSessionExpiredHandler(expireSession);
  }, [expireSession]);

  const enterLock = useCallback((kind, { fromOtherTab = false } = {}) => {
    holdRequestsForLock();
    markRelockLocked(true);
    setLock((current) => current ?? kind);
    setCargando(false);
    if (fromOtherTab) {
      setAccessToken(null);
      return;
    }
    broadcastRelock('locked');
    lockSessionOnServer().catch(() => {});
  }, []);

  const attemptRestore = useCallback(async () => {
    const wasOffline = sessionPending;
    try {
      const perfil = await restoreStoredSession(prefetchBootstrapQueries);
      if (perfil) {
        const ownerChanged = await claimOfflineCache(perfil.id, queryClient);
        await storeOfflineProfile(perfil);
        queryClient?.setQueryData(['me'], perfil);
        if (ownerChanged) prefetchBootstrapQueries();
        setUsuario(perfil);
      }
      setOfflineSessionMode(false);
      setOfflineProfile(null);
      setSessionPending(false);
      setRestoreAttempts(0);
      if (wasOffline) queryClient?.invalidateQueries();
    } catch (error) {
      if (error?.status === 423) {
        setSessionPending(false);
        enterLock(offlineProfile ? 'warm' : 'cold');
      } else if (isSessionRejected(error)) {
        setSessionPending(false);
        expireSession();
      } else {
        setOfflineSessionMode(true);
        setOfflineProfile(await readOfflineProfile());
        setSessionPending(true);
        setRestoreAttempts((attempts) => attempts + 1);
      }
    } finally {
      setCargando(false);
    }
  }, [queryClient, expireSession, sessionPending, prefetchBootstrapQueries, offlineProfile, enterLock]);

  const resumeRestore = useCallback(() => {
    resetCircuits();
    if (isRelockMarkedLocked()) {
      enterLock('warm');
      return Promise.resolve();
    }
    return attemptRestore();
  }, [attemptRestore, enterLock]);

  const finishUnlock = useCallback(async () => {
    markRelockLocked(false);
    confirmRelockTab();
    releaseHeldRequests();
    if (!usuario) {
      const perfil = await apiFetch('/me');
      await claimOfflineCache(perfil.id, queryClient);
      await storeOfflineProfile(perfil);
      queryClient?.setQueryData(['me'], perfil);
      rememberRelockProfile(perfil);
      prefetchBootstrapQueries();
      setUsuario(perfil);
      setOfflineProfile(null);
      setSessionPending(false);
      setRestoreAttempts(0);
    }
    setLock(null);
  }, [usuario, queryClient, prefetchBootstrapQueries]);

  const unlock = useCallback(async (proof) => {
    try {
      const tokens = await apiFetch('/auth/unlock', { method: 'POST', body: JSON.stringify(proof) });
      setAccessToken(tokens.accessToken);
      markSessionActive();
      setOfflineSessionMode(false);
      await finishUnlock();
      broadcastRelock('unlocked');
    } catch (error) {
      if (error?.code === 'INVALID_REFRESH_TOKEN') expireSession();
      throw error;
    }
  }, [finishUnlock, expireSession]);

  const unlockOffline = useCallback(async () => {
    if (!usuario) {
      setOfflineSessionMode(true);
      setOfflineProfile(await readOfflineProfile());
      setSessionPending(true);
      setRestoreAttempts(0);
    }
    confirmRelockTab();
    releaseHeldRequests();
    setLock(null);
  }, [usuario]);

  const enableRelock = useCallback(() => applyRelockSetting(true, usuario), [usuario]);

  useEffect(() => {
    setSessionLockedHandler(() => enterLock(usuario ? 'warm' : 'cold'));
    return () => setSessionLockedHandler(null);
  }, [usuario, enterLock]);

  const hasSession = Boolean(usuario) || sessionPending;

  useEffect(() => {
    if (lock || !hasSession) return undefined;
    const check = () => {
      if (!readRelockProfile()) return;
      if (document.visibilityState === 'hidden') {
        touchRelockSeen();
        return;
      }
      if (isHiddenTooLong()) enterLock('warm');
      else touchRelockSeen();
    };
    const heartbeat = setInterval(() => {
      if (document.visibilityState === 'visible') check();
    }, RELOCK_HEARTBEAT_MS);
    const relockWhenOnline = () => {
      if (isRelockMarkedLocked()) enterLock('warm');
    };
    document.addEventListener('visibilitychange', check);
    window.addEventListener('online', relockWhenOnline);
    return () => {
      clearInterval(heartbeat);
      document.removeEventListener('visibilitychange', check);
      window.removeEventListener('online', relockWhenOnline);
    };
  }, [lock, hasSession, enterLock]);

  useEffect(() => {
    if (typeof BroadcastChannel === 'undefined') return undefined;
    const channel = new BroadcastChannel(RELOCK_CHANNEL);
    channel.onmessage = async ({ data }) => {
      if (!readRelockProfile()) return;
      if (data === 'locked') enterLock(usuario ? 'warm' : 'cold', { fromOtherTab: true });
      if (data === 'unlocked' && lock) {
        try {
          const tokens = await apiFetch('/auth/refresh', sessionRefreshRequest());
          setAccessToken(tokens.accessToken);
          await finishUnlock();
        } catch {
          return;
        }
      }
    };
    return () => channel.close();
  }, [usuario, lock, enterLock, finishUnlock]);

  useEffect(() => {
    if (!hasSessionHint()) {
      forgetRelock();
      setCargando(false);
      return;
    }
    if (lock) {
      enterLock('cold');
      return;
    }
    attemptRestore();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (!sessionPending || isRelockMarkedLocked() || restoreAttempts === 0 || restoreAttempts > RESTORE_RETRY_DELAYS_MS.length) return undefined;
    const timer = setTimeout(attemptRestore, RESTORE_RETRY_DELAYS_MS[restoreAttempts - 1]);
    return () => clearTimeout(timer);
  }, [sessionPending, restoreAttempts, attemptRestore]);

  useEffect(() => {
    if (!sessionPending) return undefined;
    const retryWhenVisible = () => {
      if (document.visibilityState === 'visible' && !isRelockMarkedLocked()) attemptRestore();
    };
    window.addEventListener('online', resumeRestore);
    document.addEventListener('visibilitychange', retryWhenVisible);
    return () => {
      window.removeEventListener('online', resumeRestore);
      document.removeEventListener('visibilitychange', retryWhenVisible);
    };
  }, [sessionPending, attemptRestore, resumeRestore]);

  const login = useCallback(async (username, password) => {
    const tokens = await apiFetch('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    });
    recordPasswordLogin();
    if (tokens.challenge) return { mfaChallenge: tokens };
    return beginSession(tokens);
  }, [beginSession]);

  const verifyMfa = useCallback((challenge, code) => apiFetch('/auth/mfa/verify', {
    method: 'POST',
    body: JSON.stringify({ challenge, code }),
  }), []);

  const startMfaEnrollment = useCallback((challenge) => apiFetch('/auth/mfa/enrollment/start', {
    method: 'POST',
    body: JSON.stringify({ challenge }),
  }), []);

  const confirmMfaEnrollment = useCallback((challenge, code) => apiFetch('/auth/mfa/enrollment/confirm', {
    method: 'POST',
    body: JSON.stringify({ challenge, code }),
  }), []);

  // Mismo patrón que login(): guarda tokens y le pide el perfil a /me. A
  // diferencia de login, la persona queda sin roles hasta su primera
  // aprobación (ver ProgramEnrollmentApplicationService / CourseEnrollmentService).
  const register = useCallback(async (data) => {
    const tokens = await apiFetch('/auth/register', {
      method: 'POST',
      body: JSON.stringify(data),
    });
    return beginSession(tokens);
  }, [beginSession]);

  // Épica 1 Fase 2: mismo patrón que login()/register() — la diferencia entre las dos es solo
  // qué endpoint golpean, el manejo de tokens/perfil es idéntico.
  const loginWithGoogle = useCallback(async (idToken) => {
    const tokens = await apiFetch('/auth/google', {
      method: 'POST',
      body: JSON.stringify({ idToken }),
    });
    if (tokens.challenge) return { mfaChallenge: tokens };
    return beginSession(tokens);
  }, [beginSession]);

  const loginWithPasskey = useCallback(async (challengeId, credential) => {
    const tokens = await apiFetch('/auth/passkey/login/verify', {
      method: 'POST',
      body: JSON.stringify({ challengeId, credential }),
    });
    if (tokens.challenge) return { mfaChallenge: tokens };
    return beginSession(tokens);
  }, [beginSession]);

  const registerWithGoogle = useCallback(async (data) => {
    const tokens = await apiFetch('/auth/google/register', {
      method: 'POST',
      body: JSON.stringify(data),
    });
    return beginSession(tokens);
  }, [beginSession]);

  // Re-hidrata `usuario` sin pasar por login — lo necesita Catálogo después de
  // una inscripción a curso, que puede otorgar el rol ALUMNO en el momento
  // (ver PersonRoleGranter) y el usuario no debería tener que desloguearse
  // para que el resto de la app vea su rol nuevo.
  const refrescarPerfil = useCallback(async () => {
    const perfil = await apiFetch('/me');
    await storeOfflineProfile(perfil);
    queryClient?.setQueryData(['me'], perfil);
    setUsuario(perfil);
    setLoggedOut(false);
    return perfil;
  }, [queryClient]);

  const logout = useCallback(async () => {
    const legacyToken = readLegacyRefreshToken();
    const hadSession = hasSessionHint();
    setLoggedOut(true);
    clearLegalNoticeDismissal();
    limpiarSesion();
    if (hadSession) {
      try {
        await apiFetch('/auth/logout', legacyToken
          ? { method: 'POST', body: JSON.stringify({ refreshToken: legacyToken }) }
          : { method: 'POST' });
      } catch {
        // El logout local ya se aplicó; si la llamada al backend falla (red, token ya
        // vencido) no hay nada más que el usuario pueda hacer desde acá.
      }
    }
  }, [limpiarSesion]);

  const shownUser = usuario ?? (sessionPending ? offlineProfile : null);
  registerRoleLabels(shownUser?.roleDetails);

  const value = useMemo(
    () => ({ usuario: shownUser, roles: shownUser?.roles ?? [], offlineProfile, login, verifyMfa, startMfaEnrollment, confirmMfaEnrollment, beginSession, register, loginWithGoogle, loginWithPasskey, registerWithGoogle, refrescarPerfil, logout, cargando, loggedOut, sessionExpired, sessionPending, retrySession: resumeRestore, lock, unlock, unlockOffline, enableRelock }),
    [shownUser, offlineProfile, login, verifyMfa, startMfaEnrollment, confirmMfaEnrollment, beginSession, register, loginWithGoogle, loginWithPasskey, registerWithGoogle, refrescarPerfil, logout, cargando, loggedOut, sessionExpired, sessionPending, resumeRestore, lock, unlock, unlockOffline, enableRelock],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth debe usarse dentro de <AuthProvider>');
  return context;
}
