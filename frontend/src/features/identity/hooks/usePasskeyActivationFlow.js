import { useState } from 'react';
import { useStartPasskeyRegistration, useVerifyPasskeyRegistration } from '@/features/identity/hooks/usePasskeys';
import { createPasskeyCredential, suggestPasskeyDeviceName } from '@/features/identity/lib/passkeyBrowser';
import { isPasskeyChallengeExpired, isPasswordChangeRequired } from '@/features/identity/lib/passkeyErrors';
import { markPasskeyDevice } from '@/lib/passkeyDevice';

export function usePasskeyActivationFlow({ onActivated, onPasswordChangeRequired }) {
  const start = useStartPasskeyRegistration();
  const verify = useVerifyPasskeyRegistration();
  const [step, setStep] = useState('password');
  const [error, setError] = useState(null);
  const [session, setSession] = useState(null);
  const [credential, setCredential] = useState(null);
  const [deviceName] = useState(() => suggestPasskeyDeviceName());

  async function requestCredential(options) {
    setStep('waiting');
    setError(null);
    try {
      setCredential(await createPasskeyCredential(options.publicKey));
      setStep('name');
    } catch (caught) {
      setError(caught);
    }
  }

  async function submitPassword(currentPassword) {
    setError(null);
    let options;
    try {
      options = await start.mutateAsync(currentPassword);
    } catch (caught) {
      if (isPasswordChangeRequired(caught)) onPasswordChangeRequired();
      setError(caught);
      return;
    }
    setSession(options);
    await requestCredential(options);
  }

  function retryCredential() {
    return requestCredential(session);
  }

  async function submitName(name) {
    setError(null);
    try {
      const item = await verify.mutateAsync({ challengeId: session.challengeId, credential, deviceName: name.trim() });
      markPasskeyDevice(item.id);
      onActivated(item);
    } catch (caught) {
      setError(caught);
    }
  }

  function restart() {
    setError(null);
    setSession(null);
    setCredential(null);
    setStep('password');
  }

  return {
    step,
    error,
    deviceName,
    isStarting: start.isPending,
    isSaving: verify.isPending,
    mustRestart: isPasskeyChallengeExpired(error),
    submitPassword,
    retryCredential,
    submitName,
    restart,
  };
}
