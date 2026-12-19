import { useEffect, useState } from 'react';
import { Check, Copy } from 'lucide-react';
import { AuthCardTitle } from '@/components/AuthCardTitle';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { MfaCodeForm } from '@/features/identity/components/mfa/MfaCodeForm';
import { MfaQrCode } from '@/features/identity/components/mfa/MfaQrCode';
import { isChallengeExpired, mfaErrorMessage } from '@/features/identity/lib/mfaErrors';

function spaced(secret) {
  return secret.replace(/(.{4})/g, '$1 ').trim();
}

export function MfaEnrollStep({ challenge, startEnrollment, onConfirm, onExpired, onCancel }) {
  const [enrollment, setEnrollment] = useState(null);
  const [loadError, setLoadError] = useState(null);
  const [attempt, setAttempt] = useState(0);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    let active = true;
    startEnrollment(challenge)
      .then((started) => {
        if (active) setEnrollment(started);
      })
      .catch((error) => {
        if (!active) return;
        if (isChallengeExpired(error)) onExpired(mfaErrorMessage(error));
        else setLoadError(error);
      });
    return () => {
      active = false;
    };
  }, [challenge, startEnrollment, attempt, onExpired]);

  async function copySecret() {
    try {
      await navigator.clipboard.writeText(enrollment.secret);
      setCopied(true);
    } catch {
      setCopied(false);
    }
  }

  if (loadError) {
    return <LoadErrorState error={loadError} onRetry={() => setAttempt(attempt + 1)} resource="la activación" />;
  }
  if (!enrollment) return <Skeleton className="h-64 w-full" aria-label="Preparando la activación" />;

  return (
    <>
      <AuthCardTitle title="Activá la verificación en dos pasos" subtitle="Tenés acceso a todos los institutos, por eso es obligatoria." />
      <div className="flex flex-col gap-5">
        <section className="flex flex-col items-center gap-3" aria-labelledby="mfa-scan">
          <h2 id="mfa-scan" className="text-size-13 font-bold text-ink">
            1. Escaneá el código QR con tu aplicación
          </h2>
          <MfaQrCode value={enrollment.provisioningUri} />
          <div className="flex flex-col items-center gap-1.5 text-center">
            <span className="text-size-12 text-ink-faint">¿No podés escanear? Ingresá esta clave:</span>
            <code data-testid="mfa-secret" className="select-all text-size-14 font-semibold tabular-nums tracking-wider text-ink">
              {spaced(enrollment.secret)}
            </code>
            <Button type="button" variant="outline" size="sm" onClick={copySecret} aria-live="polite">
              {copied ? <Check aria-hidden="true" /> : <Copy aria-hidden="true" />}
              {copied ? 'Copiada' : 'Copiar clave'}
            </Button>
          </div>
        </section>
        <section className="flex flex-col gap-2" aria-labelledby="mfa-confirm">
          <h2 id="mfa-confirm" className="text-size-13 font-bold text-ink">
            2. Confirmá con un código
          </h2>
          <MfaCodeForm label="Código de 6 dígitos" submitLabel="Activar" busyLabel="Activando…" onSubmit={onConfirm} onExpired={onExpired} />
        </section>
        <Button type="button" variant="ghost" onClick={onCancel}>
          Cerrar sesión
        </Button>
      </div>
    </>
  );
}
