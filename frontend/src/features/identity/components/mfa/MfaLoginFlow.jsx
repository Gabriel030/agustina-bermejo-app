import { useState } from 'react';
import { MfaCodesStep } from '@/features/identity/components/mfa/MfaCodesStep';
import { MfaEnrollStep } from '@/features/identity/components/mfa/MfaEnrollStep';
import { MfaVerifyStep } from '@/features/identity/components/mfa/MfaVerifyStep';
import { useAuth } from '@/context/AuthContext';

export function MfaLoginFlow({ challenge, onExpired, onCancel }) {
  const { verifyMfa, startMfaEnrollment, confirmMfaEnrollment, beginSession } = useAuth();
  const [pending, setPending] = useState(null);

  async function verify(code) {
    const tokens = await verifyMfa(challenge.challenge, code);
    if (tokens.remainingRecoveryCodes != null) {
      setPending({ kind: 'recovery-used', tokens });
      return;
    }
    await beginSession(tokens);
  }

  async function confirm(code) {
    const confirmed = await confirmMfaEnrollment(challenge.challenge, code);
    setPending({ kind: 'codes', tokens: confirmed, codes: confirmed.recoveryCodes });
  }

  if (pending?.kind === 'codes') {
    return (
      <MfaCodesStep
        title="Guardá tus códigos de recuperación"
        subtitle="Cada uno sirve una sola vez y no se vuelven a mostrar. Si perdés la aplicación y los códigos, la cuenta solo se restablece desde el servidor."
        codes={pending.codes}
        onContinue={() => beginSession(pending.tokens)}
      />
    );
  }
  if (pending?.kind === 'recovery-used') {
    const left = pending.tokens.remainingRecoveryCodes;
    return (
      <MfaCodesStep
        title="Entraste con un código de recuperación"
        subtitle={left === 1 ? 'Te queda 1 código.' : `Te quedan ${left} códigos.`}
        notice="Cuando puedas, generá códigos nuevos desde «Seguridad» y revisá tu aplicación de verificación."
        onContinue={() => beginSession(pending.tokens)}
      />
    );
  }
  if (challenge.enrollmentRequired) {
    return <MfaEnrollStep challenge={challenge.challenge} startEnrollment={startMfaEnrollment} onConfirm={confirm} onExpired={onExpired} onCancel={onCancel} />;
  }
  return <MfaVerifyStep onSubmit={verify} onExpired={onExpired} onCancel={onCancel} />;
}
