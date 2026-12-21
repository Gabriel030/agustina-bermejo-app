import { useCallback, useEffect, useRef, useState } from 'react';
import { apiFetch } from '@/api/client';
import { useAuth } from '@/context/AuthContext';
import { getPasskeyAssertion, isPasskeyConditionalLoginAvailable, isPasskeySupported } from '@/features/identity/lib/passkeyBrowser';
import { isSilentPasskeyLoginError } from '@/features/identity/lib/passkeyLoginErrors';

export function usePasskeyLogin({ onMfaChallenge, onError }) {
  const { loginWithPasskey } = useAuth();
  const [available, setAvailable] = useState(false);
  const [waiting, setWaiting] = useState(false);
  const [conditionalRun, setConditionalRun] = useState(0);
  const conditionalController = useRef(null);

  useEffect(() => {
    if (!isPasskeySupported()) return;
    apiFetch('/auth/passkey/availability')
      .then((response) => setAvailable(response?.available === true))
      .catch(() => setAvailable(false));
  }, []);

  const signIn = useCallback(
    async ({ mediation, signal }) => {
      const options = await apiFetch('/auth/passkey/login/options', { method: 'POST' });
      const credential = await getPasskeyAssertion(options.publicKey, { mediation, signal });
      const result = await loginWithPasskey(options.challengeId, credential);
      if (result?.mfaChallenge) onMfaChallenge(result.mfaChallenge);
    },
    [loginWithPasskey, onMfaChallenge],
  );

  useEffect(() => {
    if (!available) return undefined;
    const controller = new AbortController();
    conditionalController.current = controller;
    isPasskeyConditionalLoginAvailable()
      .then((conditional) => (conditional && !controller.signal.aborted ? signIn({ mediation: 'conditional', signal: controller.signal }) : null))
      .catch((error) => {
        if (isSilentPasskeyLoginError(error) || error?.code === 'PASSKEY_CANCELLED') return;
        onError(error);
      });
    return () => controller.abort();
  }, [available, conditionalRun, signIn, onError]);

  const abortConditional = useCallback(() => conditionalController.current?.abort(), []);
  const resumeConditional = useCallback(() => setConditionalRun((run) => run + 1), []);

  const signInWithButton = useCallback(async () => {
    abortConditional();
    onError(null);
    setWaiting(true);
    try {
      await signIn({});
    } catch (error) {
      if (!isSilentPasskeyLoginError(error)) onError(error);
      resumeConditional();
    } finally {
      setWaiting(false);
    }
  }, [abortConditional, onError, resumeConditional, signIn]);

  return { available, waiting, signInWithButton, abortConditional, resumeConditional };
}
