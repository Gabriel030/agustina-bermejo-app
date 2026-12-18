import { useState } from 'react';
import { CircleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { useCooldown } from '@/features/identity/lib/useCooldown';
import { formatCountdown, isChallengeExpired, mfaErrorMessage, mfaLockSeconds } from '@/features/identity/lib/mfaErrors';

export function MfaCodeForm({ label, submitLabel, busyLabel, recovery = false, onSubmit, onExpired }) {
  const [code, setCode] = useState('');
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const lock = useCooldown();

  async function handleSubmit(event) {
    event.preventDefault();
    if (!code.trim()) {
      setError('Ingresá el código.');
      return;
    }
    setError(null);
    setBusy(true);
    try {
      await onSubmit(code.trim());
    } catch (err) {
      if (isChallengeExpired(err)) {
        onExpired(mfaErrorMessage(err));
        return;
      }
      const lockSeconds = mfaLockSeconds(err);
      if (lockSeconds > 0) lock.start(lockSeconds);
      setError(lockSeconds > 0 ? null : mfaErrorMessage(err));
      setCode('');
    } finally {
      setBusy(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-3.5">
      <div>
        <label htmlFor="mfa-code" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
          {label}
        </label>
        <Input
          id="mfa-code"
          autoFocus
          value={code}
          onChange={(event) => setCode(event.target.value)}
          inputMode={recovery ? 'text' : 'numeric'}
          autoComplete="one-time-code"
          maxLength={recovery ? 11 : 6}
          placeholder={recovery ? 'XXXXX-XXXXX' : '000000'}
          className="tabular-nums tracking-widest"
          disabled={busy || lock.active}
        />
      </div>
      {error && (
        <Notice tone="danger" role="alert" className="flex items-start gap-2">
          <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
          <span>{error}</span>
        </Notice>
      )}
      {lock.active && (
        <Notice tone="warning" role="alert">
          Demasiados intentos. Probá de nuevo en <b className="tabular-nums">{formatCountdown(lock.secondsLeft)}</b>. Esto cuenta también los códigos de recuperación.
        </Notice>
      )}
      <Button type="submit" variant="primary" disabled={busy || lock.active} className="w-full rounded-control py-6 text-size-14-5 font-bold">
        {busy ? busyLabel : submitLabel}
      </Button>
    </form>
  );
}
