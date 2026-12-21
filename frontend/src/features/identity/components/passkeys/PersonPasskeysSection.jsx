import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { ModalMotivo } from '@/components/ModalMotivo';
import { Skeleton } from '@/components/Skeleton';
import { PasskeyDeviceRow } from '@/features/identity/components/passkeys/PasskeyDeviceRow';
import { usePasskeyAvailability } from '@/features/identity/hooks/usePasskeys';
import { usePersonPasskeys, useRevokePersonPasskeys } from '@/features/identity/hooks/usePersonPasskeys';

const MIN_REASON_LENGTH = 5;
const MAX_REASON_LENGTH = 200;

function revokeErrorMessage(error) {
  if (error?.status === 403) return 'No tenés permiso para revocar estas huellas.';
  return 'No pudimos revocar las huellas. Probá de nuevo.';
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
        title="No tenés permiso para ver las huellas de otra persona"
        description="Las ven y las revocan la Dirección y la Administración."
      />
    );
  }
  if (query.isError) {
    return <LoadErrorState error={query.error} onRetry={query.refetch} resource="las huellas" bare />;
  }
  const items = query.data?.items ?? [];
  if (items.length === 0) {
    return <EmptyState title={`${personName} no tiene el ingreso con huella activado.`} description="Ingresa con su contraseña." />;
  }
  return (
    <div className="flex flex-col gap-3">
      <ul className="flex flex-col gap-2" aria-label={`Huellas activas de ${personName}`}>
        {items.map((passkey) => (
          <PasskeyDeviceRow key={passkey.id} passkey={passkey} readOnly />
        ))}
      </ul>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-size-12 text-ink-faint">Revocar deja sin efecto todas sus huellas y cierra sus sesiones abiertas. Sigue entrando con su contraseña.</p>
        <Button type="button" variant="destructive" size="sm" onClick={onRevoke}>
          Revocar huellas
        </Button>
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
    <section className="flex flex-col gap-3" aria-labelledby="person-passkeys-title">
      <h3 id="person-passkeys-title" className="text-size-12 font-semibold uppercase tracking-wider text-ink-faint">
        Ingreso con huella
      </h3>
      <SectionBody query={query} personName={personName} onRevoke={() => setOpen(true)} />
      <ModalMotivo
        open={open}
        onClose={close}
        onConfirmar={confirm}
        confirmando={revoke.isPending}
        requerido
        titulo={`Revocar las huellas de ${personName}`}
        descripcion="Todas sus huellas dejan de servir y se cierran sus sesiones. El motivo queda en la auditoría."
        placeholder="Motivo de la revocación"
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
