import { useState } from 'react';
import { CircleAlert, ShieldCheck } from 'lucide-react';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { RecoveryCodesPanel } from '@/components/RecoveryCodesPanel';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { PasswordInput } from '@/components/ui/password-input';
import { MfaQrCode } from '@/features/identity/components/mfa/MfaQrCode';
import {
  useConfirmMfaEnrollment,
  useDisableMfa,
  useMfaStatus,
  useRegenerateMfaRecoveryCodes,
  useStartMfaEnrollment,
} from '@/features/identity/hooks/useMfa';
import { mfaErrorMessage } from '@/features/identity/lib/mfaErrors';

function Field({ id, label, hint, children }) {
  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
        {label}
      </label>
      {children}
      {hint && <p className="mt-1.5 text-size-12 text-ink-faint">{hint}</p>}
    </div>
  );
}

function ErrorNotice({ error }) {
  if (!error) return null;
  return (
    <Notice tone="danger" role="alert" className="flex items-start gap-2">
      <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
      <span>{mfaErrorMessage(error)}</span>
    </Notice>
  );
}

function CodeInput({ id, value, onChange, disabled }) {
  return (
    <Input
      id={id}
      value={value}
      onChange={(event) => onChange(event.target.value)}
      inputMode="text"
      autoComplete="one-time-code"
      maxLength={11}
      placeholder="000000"
      className="tabular-nums tracking-widest"
      disabled={disabled}
    />
  );
}

function EnableFlow({ onDone }) {
  const start = useStartMfaEnrollment();
  const confirm = useConfirmMfaEnrollment();
  const [password, setPassword] = useState('');
  const [code, setCode] = useState('');
  const [codes, setCodes] = useState(null);
  const started = start.data;

  async function handleStart(event) {
    event.preventDefault();
    try {
      await start.mutateAsync(password);
    } catch {
      setPassword('');
    }
  }

  async function handleConfirm(event) {
    event.preventDefault();
    try {
      const result = await confirm.mutateAsync(code.trim());
      setCodes(result.recoveryCodes);
    } catch {
      setCode('');
    }
  }

  if (codes) {
    return (
      <div className="flex flex-col gap-3">
        <Notice tone="success" role="status">
          La verificación en dos pasos quedó activa. Guardá estos códigos de recuperación: sirven una sola vez y no se vuelven a mostrar.
        </Notice>
        <RecoveryCodesPanel codes={codes} />
        <div>
          <Button type="button" variant="outline" onClick={onDone}>
            Listo, ya los guardé
          </Button>
        </div>
      </div>
    );
  }

  if (!started) {
    return (
      <form onSubmit={handleStart} className="flex max-w-sm flex-col gap-3">
        <Field id="mfa-enable-password" label="Contraseña actual" hint="Si tu cuenta tiene contraseña, la pedimos para confirmar que sos vos.">
          <PasswordInput id="mfa-enable-password" value={password} onChange={(event) => setPassword(event.target.value)} disabled={start.isPending} />
        </Field>
        <ErrorNotice error={start.error} />
        <div className="flex gap-2">
          <Button type="submit" disabled={start.isPending}>
            {start.isPending ? 'Preparando…' : 'Continuar'}
          </Button>
          <Button type="button" variant="ghost" onClick={onDone}>
            Cancelar
          </Button>
        </div>
      </form>
    );
  }

  return (
    <form onSubmit={handleConfirm} className="flex max-w-sm flex-col gap-4">
      <div className="flex flex-col items-start gap-3">
        <p className="text-size-13 font-semibold text-ink">1. Escaneá el código QR con tu aplicación de verificación</p>
        <MfaQrCode value={started.provisioningUri} />
        <p className="text-size-12 text-ink-faint">
          ¿No podés escanear? Ingresá esta clave:{' '}
          <code data-testid="mfa-secret" className="select-all font-semibold tabular-nums tracking-wider text-ink">
            {started.secret.replace(/(.{4})/g, '$1 ').trim()}
          </code>
        </p>
      </div>
      <Field id="mfa-enable-code" label="2. Confirmá con un código de 6 dígitos">
        <CodeInput id="mfa-enable-code" value={code} onChange={setCode} disabled={confirm.isPending} />
      </Field>
      <ErrorNotice error={confirm.error} />
      <div className="flex gap-2">
        <Button type="submit" disabled={confirm.isPending || !code.trim()}>
          {confirm.isPending ? 'Activando…' : 'Activar'}
        </Button>
        <Button type="button" variant="ghost" onClick={onDone}>
          Cancelar
        </Button>
      </div>
    </form>
  );
}

function DisableFlow({ onDone }) {
  const disable = useDisableMfa();
  const [password, setPassword] = useState('');
  const [code, setCode] = useState('');

  async function handleSubmit(event) {
    event.preventDefault();
    try {
      await disable.mutateAsync({ currentPassword: password, code: code.trim() });
      onDone();
    } catch {
      setCode('');
    }
  }

  return (
    <form onSubmit={handleSubmit} className="flex max-w-sm flex-col gap-3">
      <Field id="mfa-disable-password" label="Contraseña actual" hint="Si tu cuenta tiene contraseña.">
        <PasswordInput id="mfa-disable-password" value={password} onChange={(event) => setPassword(event.target.value)} disabled={disable.isPending} />
      </Field>
      <Field id="mfa-disable-code" label="Código de tu aplicación o de recuperación">
        <CodeInput id="mfa-disable-code" value={code} onChange={setCode} disabled={disable.isPending} />
      </Field>
      <ErrorNotice error={disable.error} />
      <div className="flex gap-2">
        <Button type="submit" variant="outline" className="text-danger hover:border-danger hover:text-danger" disabled={disable.isPending || !code.trim()}>
          {disable.isPending ? 'Desactivando…' : 'Desactivar verificación en dos pasos'}
        </Button>
        <Button type="button" variant="ghost" onClick={onDone}>
          Cancelar
        </Button>
      </div>
    </form>
  );
}

function RegenerateFlow({ onDone }) {
  const regenerate = useRegenerateMfaRecoveryCodes();
  const [code, setCode] = useState('');
  const [codes, setCodes] = useState(null);

  async function handleSubmit(event) {
    event.preventDefault();
    try {
      const result = await regenerate.mutateAsync(code.trim());
      setCodes(result.recoveryCodes);
    } catch {
      setCode('');
    }
  }

  if (codes) {
    return (
      <div className="flex flex-col gap-3">
        <Notice tone="success" role="status">
          Estos son tus códigos nuevos. Los anteriores ya no sirven y estos no se vuelven a mostrar.
        </Notice>
        <RecoveryCodesPanel codes={codes} />
        <div>
          <Button type="button" variant="outline" onClick={onDone}>
            Listo, ya los guardé
          </Button>
        </div>
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit} className="flex max-w-sm flex-col gap-3">
      <Field id="mfa-regenerate-code" label="Código actual de la aplicación" hint="Generar códigos nuevos invalida los anteriores.">
        <CodeInput id="mfa-regenerate-code" value={code} onChange={setCode} disabled={regenerate.isPending} />
      </Field>
      <ErrorNotice error={regenerate.error} />
      <div className="flex gap-2">
        <Button type="submit" disabled={regenerate.isPending || !code.trim()}>
          {regenerate.isPending ? 'Generando…' : 'Generar códigos nuevos'}
        </Button>
        <Button type="button" variant="ghost" onClick={onDone}>
          Cancelar
        </Button>
      </div>
    </form>
  );
}

export function MfaSettingsSection() {
  const query = useMfaStatus();
  const [flow, setFlow] = useState(null);
  const close = () => setFlow(null);

  if (query.isLoading) return <Skeleton className="h-24 w-full" aria-label="Cargando la verificación en dos pasos" />;
  if (query.isError) return <LoadErrorState error={query.error} onRetry={query.refetch} resource="la verificación en dos pasos" />;

  const status = query.data;

  return (
    <div className="flex flex-col gap-4">
      <h3 className="text-size-14 font-semibold text-ink">Verificación en dos pasos</h3>
      {!status.available ? (
        <Notice tone="neutral" role="note">
          La verificación en dos pasos no está disponible en esta instalación.
        </Notice>
      ) : (
        <>
          <div className="flex items-center gap-2 text-size-13 text-ink">
            <ShieldCheck className="size-5 text-primary" aria-hidden="true" />
            <span>
              Estado: <b>{status.enabled ? 'activa' : 'desactivada'}</b>
              {status.enabled && ` · Te quedan ${status.remainingRecoveryCodes} de ${status.totalRecoveryCodes} códigos de recuperación.`}
            </span>
          </div>
          {!status.enabled && !flow && (
            <>
              <p className="text-size-13 text-ink-soft">Además de la contraseña, te pedimos un código de una aplicación de verificación (Google Authenticator, Authy u otra).</p>
              <div>
                <Button type="button" onClick={() => setFlow('enable')}>
                  Activar verificación en dos pasos
                </Button>
              </div>
            </>
          )}
          {status.enabled && status.required && (
            <Notice tone="warning" role="note">
              Es obligatoria para tu rol: no se puede desactivar.
            </Notice>
          )}
          {status.enabled && !flow && (
            <div className="flex flex-wrap gap-2">
              <Button type="button" variant="outline" onClick={() => setFlow('regenerate')}>
                Generar códigos nuevos
              </Button>
              {!status.required && (
                <Button type="button" variant="outline" className="text-danger hover:border-danger hover:text-danger" onClick={() => setFlow('disable')}>
                  Desactivar
                </Button>
              )}
            </div>
          )}
          {flow === 'enable' && <EnableFlow onDone={close} />}
          {flow === 'disable' && <DisableFlow onDone={close} />}
          {flow === 'regenerate' && <RegenerateFlow onDone={close} />}
        </>
      )}
    </div>
  );
}
