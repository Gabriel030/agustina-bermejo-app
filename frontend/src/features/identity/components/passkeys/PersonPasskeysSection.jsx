import { useId, useState } from 'react';
import { Trash2 } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { ModalMotivo } from '@/components/ModalMotivo';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { PasskeyDeviceRow } from '@/features/identity/components/passkeys/PasskeyDeviceRow';
import { usePasskeyAvailability } from '@/features/identity/hooks/usePasskeys';
import { usePersonPasskeys, useRevokePersonPasskeys } from '@/features/identity/hooks/usePersonPasskeys';

const MIN_REASON_LENGTH = 5;
const MAX_REASON_LENGTH = 200;

function revokeErrorMessage(error) {
  if (error?.status === 403) return 'No tenés permiso para revocar estas huellas.';
  return 'No pudimos revocar las huellas. Probá de nuevo.';
}

function activeDevicesLabel(count) {
  return count === 1 ? '1 dispositivo activo' : `${count} dispositivos activos`;
}

function revokeTitle(count, personName) {
  const subject = count === 1 ? 'la huella' : `las ${count} huellas`;
  return `¿Revocar ${subject} de ${personName}?`;
}

function SectionBody({ query, personName, onRevoke }) {
  if (query.isPending) {
    return (
      <div role="status" aria-label="Cargando las huellas" className="flex flex-col gap-2">
        <Skeleton className="h-16" />
      </div>
    );
  }
  if (query.error?.status === 403) {
    return (
      <EmptyState
        variant="forbidden"
        title="No tenés permiso para ver esta sección"
        description="Solo la administración y la dirección pueden revisar o revocar el ingreso con huella."
      />
    );
  }
  if (query.isError) {
    return <LoadErrorState error={query.error} onRetry={query.refetch} resource="las huellas" bare />;
  }
  const items = query.data?.items ?? [];
  if (items.length === 0) {
    return (
      <div className="flex flex-col gap-2">
        <StatusPill tone="neutral">Sin dispositivos</StatusPill>
        <p className="text-size-12 text-ink-faint">Esta persona no activó el ingreso con huella.</p>
      </div>
    );
  }
  return (
    <div className="flex flex-col gap-3">
      <StatusPill tone="success">{activeDevicesLabel(items.length)}</StatusPill>
      <ul className="flex flex-col gap-2" aria-label={`Huellas activas de ${personName}`}>
        {items.map((passkey) => (
          <PasskeyDeviceRow key={passkey.id} passkey={passkey} readOnly />
        ))}
      </ul>
      <div className="flex flex-col items-start gap-2">
        <Button type="button" variant="destructive" size="sm" onClick={onRevoke} className="max-md:min-h-11">
          <Trash2 aria-hidden="true" />
          Revocar huellas
        </Button>
        <p className="text-size-12 text-ink-faint">
          Usalo si la persona perdió el celular. Se cierran sus sesiones y puede seguir entrando con su contraseña.
        </p>
      </div>
    </div>
  );
}

export function PersonPasskeysSection({ ownerPath, personName, framed = false }) {
  const availability = usePasskeyAvailability();
  const available = availability.data?.available === true;
  const query = usePersonPasskeys(ownerPath, { enabled: available });
  const revoke = useRevokePersonPasskeys(ownerPath);
  const [open, setOpen] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const titleId = useId();
  const activeCount = query.data?.items?.length ?? 0;

  if (availability.isPending) return <Skeleton className={framed ? 'mt-4 h-24' : 'h-24'} />;
  if (!available || query.error?.status === 404) return null;

  function close() {
    setOpen(false);
    setErrorMessage('');
  }

  async function confirm(reason) {
    try {
      await revoke.mutateAsync(reason);
    } catch (error) {
      setErrorMessage(revokeErrorMessage(error));
      return false;
    }
    close();
    toast.success(`Revocamos las huellas de ${personName} y cerramos sus sesiones.`);
    return true;
  }

  const section = (
    <section className="flex flex-col gap-3" aria-labelledby={titleId}>
      <h3 id={titleId} className={framed ? 'text-size-14 font-semibold text-ink' : 'text-size-12 font-semibold uppercase tracking-wider text-ink-faint'}>
        Ingreso con huella
      </h3>
      <SectionBody query={query} personName={personName} onRevoke={() => setOpen(true)} />
      <ModalMotivo
        open={open}
        onClose={close}
        onConfirmar={confirm}
        confirmando={revoke.isPending}
        requerido
        titulo={revokeTitle(activeCount, personName)}
        descripcion="No podrá entrar con huella en ningún dispositivo y se cerrarán sus sesiones. Su contraseña sigue funcionando. Queda registrado en la auditoría."
        label="Motivo (obligatorio, mínimo 5 caracteres)"
        placeholder="Ej.: perdió el celular"
        confirmarLabel="Revocar"
        confirmarVariant="destructive"
        minLength={MIN_REASON_LENGTH}
        maxLength={MAX_REASON_LENGTH}
        showCounter
        disableUntilMinLength
        mensajeRequerido="El motivo de la revocación es obligatorio."
        errorMessage={errorMessage}
      />
    </section>
  );
  return framed ? <Card className="mt-4 p-5">{section}</Card> : section;
}
