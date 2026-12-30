import { useState } from 'react';
import { CircleAlert, CircleCheck, Fingerprint, Smartphone } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { PasskeyActivationDialog } from '@/features/identity/components/passkeys/PasskeyActivationDialog';
import { PasskeyDeviceRow } from '@/features/identity/components/passkeys/PasskeyDeviceRow';
import { PasskeyRemoveDialog } from '@/features/identity/components/passkeys/PasskeyRemoveDialog';
import { PasskeyRenameDialog } from '@/features/identity/components/passkeys/PasskeyRenameDialog';
import { PasskeyRequireCodeOption } from '@/features/identity/components/passkeys/PasskeyRequireCodeOption';
import { usePasskeyAvailability, usePasskeys } from '@/features/identity/hooks/usePasskeys';
import { isPasskeySupported } from '@/features/identity/lib/passkeyBrowser';
import { isPasswordChangeRequired } from '@/features/identity/lib/passkeyErrors';
import { formatDate } from '@/lib/billing';
import { forgetPasskeyDeviceIfRemoved } from '@/lib/passkeyDevice';

const MAX_PASSKEYS = 10;
const TEMPORARY_PASSWORD_MESSAGE = 'Primero cambiá tu contraseña temporal. Después vas a poder activar la huella.';
const UNSUPPORTED_MESSAGE =
  'Este dispositivo o esta página no permite el ingreso con huella. Si estás en la red del instituto, pedile a la administración que active la conexión segura. Vas a seguir ingresando con tu contraseña.';

function PasskeyExpiryNote({ expiresAt }) {
  if (new Date(expiresAt) < new Date()) {
    return (
      <Notice tone="warning" icon={CircleAlert} role="note">
        La huella venció. Ingresá con tu contraseña para volver a usarla.
      </Notice>
    );
  }
  return (
    <p className="text-size-12 text-ink-faint">
      Vence el {formatDate(expiresAt)}. Cada vez que ingresás con tu contraseña se renueva.
    </p>
  );
}

function SectionShell({ children }) {
  return (
    <div className="flex flex-col gap-4">
      <h3 className="text-size-14 font-semibold text-ink">Ingreso con huella</h3>
      {children}
    </div>
  );
}

export function PasskeySettingsSection() {
  const availability = usePasskeyAvailability();
  const supported = isPasskeySupported();
  const query = usePasskeys({ enabled: availability.data?.available === true });
  const [activating, setActivating] = useState(false);
  const [renaming, setRenaming] = useState(null);
  const [removing, setRemoving] = useState(null);
  const [feedback, setFeedback] = useState(null);
  const [passwordChangePending, setPasswordChangePending] = useState(false);

  if (!availability.data?.available) return null;

  if (query.isLoading) {
    return (
      <SectionShell>
        <div role="status" aria-label="Cargando el ingreso con huella">
          <Skeleton className="h-24 w-full" />
        </div>
      </SectionShell>
    );
  }

  const temporaryPassword = passwordChangePending || isPasswordChangeRequired(query.error);

  if (query.isError && !temporaryPassword) {
    return (
      <SectionShell>
        <LoadErrorState error={query.error} onRetry={query.refetch} resource="tus dispositivos" bare />
      </SectionShell>
    );
  }

  const data = query.data;
  const items = data?.items ?? [];
  const limitReached = items.length >= MAX_PASSKEYS;
  const hasItems = items.length > 0;
  const blocked = !supported || temporaryPassword || limitReached;
  const activateLabel = hasItems ? 'Activar en este dispositivo' : 'Activar ingreso con huella';
  const activateButton = (
    <Button type="button" variant="primary" disabled={blocked} onClick={() => setActivating(true)} className="max-md:min-h-11">
      {activateLabel}
    </Button>
  );

  function handleActivated(item) {
    setActivating(false);
    setFeedback(`Listo, activaste el ingreso con huella en «${item.deviceName}».`);
  }

  function handleRemoved(passkey) {
    forgetPasskeyDeviceIfRemoved(passkey.id, items.filter((item) => item.id !== passkey.id).length);
    setRemoving(null);
    setFeedback(`Quitamos «${passkey.deviceName}». Ya no podés entrar con ese dispositivo.`);
  }

  return (
    <SectionShell>
      <p className="text-size-13 text-ink-soft">Entrá con la huella, el rostro o el PIN de tu dispositivo, sin escribir la contraseña. Tu contraseña sigue funcionando.</p>
      {feedback && (
        <Notice tone="success" icon={CircleCheck} role="status">
          {feedback}
        </Notice>
      )}
      {!supported && (
        <Notice tone="neutral" icon={Smartphone} role="note">
          {UNSUPPORTED_MESSAGE}
        </Notice>
      )}
      {temporaryPassword && (
        <Notice tone="warning" icon={CircleAlert} role="note">
          {TEMPORARY_PASSWORD_MESSAGE}
        </Notice>
      )}
      {limitReached && !temporaryPassword && (
        <Notice tone="warning" icon={CircleAlert} role="note">
          Llegaste al máximo de {MAX_PASSKEYS} dispositivos. Quitá uno para activar otro.
        </Notice>
      )}
      {hasItems ? (
        <ul className="flex flex-col gap-2" aria-label="Dispositivos con ingreso con huella">
          {items.map((passkey) => (
            <PasskeyDeviceRow key={passkey.id} passkey={passkey} onRename={setRenaming} onRemove={setRemoving} />
          ))}
        </ul>
      ) : (
        !blocked && (
          <EmptyState
            icon={Fingerprint}
            title="No activaste ningún dispositivo"
            description="Activala en este dispositivo para entrar con un toque."
            action={activateButton}
            className="rounded-card border border-border"
          />
        )
      )}
      {hasItems && data?.expiresAt && <PasskeyExpiryNote expiresAt={data.expiresAt} />}
      {data?.mfaEnabled && <PasskeyRequireCodeOption enabled={data.requireMfaCode} lockedByRole={data.mfaRequiredByRole} />}
      {(hasItems || blocked) && <div>{activateButton}</div>}
      {activating && (
        <PasskeyActivationDialog
          open
          onOpenChange={setActivating}
          onActivated={handleActivated}
          onPasswordChangeRequired={() => {
            setActivating(false);
            setPasswordChangePending(true);
          }}
        />
      )}
      {renaming && <PasskeyRenameDialog passkey={renaming} onClose={() => setRenaming(null)} />}
      {removing && <PasskeyRemoveDialog passkey={removing} onClose={() => setRemoving(null)} onRemoved={handleRemoved} />}
    </SectionShell>
  );
}
