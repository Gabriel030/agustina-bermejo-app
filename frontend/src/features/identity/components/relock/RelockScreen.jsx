import { useState } from 'react';
import { GoogleLogin } from '@react-oauth/google';
import { CircleAlert, Fingerprint } from 'lucide-react';
import { apiFetch } from '@/api/client';
import { describeError } from '@/api/describeError';
import { Card } from '@/components/Card';
import { InstitutionBrand } from '@/components/InstitutionBrand';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { PasswordInput } from '@/components/ui/password-input';
import { useAuth } from '@/context/AuthContext';
import { bufferToBase64Url, getPasskeyAssertion, isPasskeySupported } from '@/features/identity/lib/passkeyBrowser';
import { useCooldown } from '@/features/identity/lib/useCooldown';
import { forgetPasskeyDevice, isPasskeyDevice } from '@/lib/passkeyDevice';
import { ROLE_LABELS } from '@/lib/activeRole';
import { readRelockProfile } from '@/lib/sessionRelock';

const FAILURES_BEFORE_WAIT = 3;
const WAIT_STEP_SECONDS = 5;
const MAX_WAIT_SECONDS = 60;

const isOffline = () => navigator.onLine === false;

function confirmOnThisDevice() {
  const challenge = bufferToBase64Url(crypto.getRandomValues(new Uint8Array(32)).buffer);
  return getPasskeyAssertion({ challenge, userVerification: 'required' });
}

function messageFor(error) {
  if (error?.code === 'PASSKEY_CANCELLED' || error?.code === 'PASSKEY_TIMEOUT') return 'No confirmaste tu identidad. Probá de nuevo.';
  if (error?.code === 'INVALID_CREDENTIALS') return 'La contraseña no es correcta.';
  if (error?.code === 'ACCOUNT_LOCKED') return 'La cuenta está bloqueada por intentos fallidos. Probá de nuevo en unos minutos.';
  if (error?.code === 'INVALID_PASSKEY') return 'Esa huella no corresponde a esta sesión. Usá tu contraseña.';
  if (error?.name === 'NetworkError') return 'Necesitás conexión para confirmar. Probá de nuevo.';
  return describeError(error);
}

export function RelockScreen() {
  const { unlock, unlockOffline, logout } = useAuth();
  const [profile] = useState(readRelockProfile);
  const [hasPasskey, setHasPasskey] = useState(() => isPasskeyDevice() && isPasskeySupported());
  const [mode, setMode] = useState(hasPasskey ? 'passkey' : 'password');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [failures, setFailures] = useState(0);
  const [confirmingExit, setConfirmingExit] = useState(false);
  const cooldown = useCooldown();
  const offlineWithoutPasskey = isOffline() && !hasPasskey;

  async function run(action) {
    setError(null);
    setBusy(true);
    try {
      await action();
    } catch (caught) {
      setError(messageFor(caught));
      if (caught?.code === 'INVALID_PASSKEY') {
        forgetPasskeyDevice();
        setHasPasskey(false);
        setMode('password');
      }
      if (caught?.code === 'INVALID_CREDENTIALS') {
        const count = failures + 1;
        setFailures(count);
        if (count >= FAILURES_BEFORE_WAIT) {
          cooldown.start(Math.min(WAIT_STEP_SECONDS * (count - FAILURES_BEFORE_WAIT + 1), MAX_WAIT_SECONDS));
        }
      }
    } finally {
      setBusy(false);
    }
  }

  function withPasskey() {
    return run(async () => {
      if (isOffline()) {
        await confirmOnThisDevice();
        await unlockOffline();
        return;
      }
      const options = await apiFetch('/auth/passkey/login/options', { method: 'POST' });
      const credential = await getPasskeyAssertion(options.publicKey);
      await unlock({ challengeId: options.challengeId, credential }).catch((error) => {
        if (error?.code !== 'INVALID_CREDENTIALS') throw error;
        throw Object.assign(new Error(error.code), { code: 'ACCOUNT_LOCKED' });
      });
    });
  }

  function withPassword(event) {
    event.preventDefault();
    if (isOffline()) {
      setError('Para usar la contraseña necesitás conexión.');
      return;
    }
    if (!password) {
      setError('Ingresá tu contraseña.');
      return;
    }
    run(() => unlock({ password }));
  }

  function retry() {
    setError(isOffline() ? 'Seguís sin conexión.' : null);
  }

  function exit() {
    if (isOffline() && !confirmingExit) {
      setConfirmingExit(true);
      return;
    }
    logout();
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-4">
      <Card className="w-full max-w-[436px] p-10 pb-9">
        <div className="flex flex-col gap-3.5">
          <InstitutionBrand />
          <h2 className="text-center font-heading text-size-20 font-bold text-ink">Confirmá que sos vos para seguir</h2>
          {profile?.name && (
            <p className="text-center text-size-13 text-ink-soft">
              {profile.name}
              {profile.role && <span className="block text-ink-faint">{ROLE_LABELS[profile.role] ?? profile.role}</span>}
            </p>
          )}
          {error && (
            <Notice tone="danger" role="alert" className="flex items-start gap-2">
              <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
              <span>{error}</span>
            </Notice>
          )}

          {offlineWithoutPasskey ? (
            <>
              <p className="text-center text-size-13 text-ink-soft">Necesitás conexión.</p>
              <Button type="button" variant="primary" onClick={retry}>
                Reintentar
              </Button>
            </>
          ) : mode === 'passkey' ? (
            <>
              <Button type="button" variant="primary" disabled={busy} aria-busy={busy || undefined} onClick={withPasskey} className="w-full gap-2 py-6 font-bold">
                <Fingerprint aria-hidden="true" />
                {busy ? 'Desbloqueando…' : 'Desbloquear con huella o rostro'}
              </Button>
              <Button type="button" variant="outline" disabled={busy} onClick={() => { setError(null); setMode('password'); }}>
                Usar contraseña
              </Button>
            </>
          ) : (
            <form onSubmit={withPassword} className="flex flex-col gap-3.5">
              <label className="flex flex-col gap-1.5 text-size-12 font-semibold text-ink-soft">
                Contraseña
                <PasswordInput autoComplete="current-password" value={password} onChange={(event) => setPassword(event.target.value)} disabled={busy} />
              </label>
              <Button type="submit" variant="primary" disabled={busy || cooldown.active} className="w-full py-6 font-bold">
                {busy ? 'Desbloqueando…' : cooldown.active ? `Reintentar en ${cooldown.secondsLeft} s` : 'Desbloquear'}
              </Button>
              <div className="flex justify-center">
                <GoogleLogin onSuccess={({ credential }) => run(() => unlock({ idToken: credential }))} onError={() => setError('No pudimos confirmar con Google.')} width="316" />
              </div>
              {hasPasskey && (
                <Button type="button" variant="outline" disabled={busy} onClick={() => { setError(null); setMode('passkey'); }}>
                  Volver a huella o rostro
                </Button>
              )}
            </form>
          )}

          {confirmingExit && (
            <Notice tone="warning" role="status">
              Vas a necesitar conexión para volver a entrar.
            </Notice>
          )}
          <Button type="button" variant="ghost" onClick={exit}>
            {confirmingExit ? 'Cerrar sesión igual' : 'Cerrar sesión'}
          </Button>
        </div>
      </Card>
    </div>
  );
}
