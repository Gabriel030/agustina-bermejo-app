import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { ModalMotivo } from '@/components/ModalMotivo';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Textarea } from '@/components/ui/textarea';
import { useDebtBlockExceptions, useGrantDebtBlockException, useRevokeDebtBlockException } from '@/features/billing/hooks/useDebtBlock';
import { formatearFechaCorta } from '@/lib/avisos';
import { DEBT_BLOCK_CONTEXTS, DEBT_BLOCK_CONTEXT_LABELS } from './debtBlockLabels';

const REASON_MAX = 500;

const GRANT_ERROR_MESSAGES = {
  DEBT_BLOCK_EXCEPTION_ALREADY_ACTIVE: 'El alumno ya tiene una habilitación vigente para esta inscripción.',
  DEBT_BLOCK_STUDENT_NOT_FOUND: 'No se encontró el alumno.',
};

const REVOKE_ERROR_MESSAGES = {
  DEBT_BLOCK_EXCEPTION_ALREADY_REVOKED: 'La habilitación ya estaba revocada.',
  DEBT_BLOCK_EXCEPTION_NOT_FOUND: 'No se encontró la habilitación.',
};

function GrantDialog({ open, onClose, onGrant, granting }) {
  const [context, setContext] = useState(DEBT_BLOCK_CONTEXTS[0].key);
  const [reason, setReason] = useState('');
  const [error, setError] = useState('');

  async function confirm() {
    if (!reason.trim()) {
      setError('El motivo es obligatorio.');
      return;
    }
    const saved = await onGrant({ context, reason: reason.trim() });
    if (saved) {
      setReason('');
      setError('');
    }
  }

  return (
    <Dialog open={open} onOpenChange={(value) => !value && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Habilitar excepción</DialogTitle>
          <DialogDescription>Rige hasta que se revoque y queda registrada con tu nombre y la fecha.</DialogDescription>
        </DialogHeader>
        <fieldset className="flex flex-col gap-1">
          <legend className="mb-1 text-size-14 font-semibold text-ink">Habilitar al alumno para</legend>
          <RadioGroup value={context} onValueChange={setContext} aria-label="Habilitar al alumno para">
            {DEBT_BLOCK_CONTEXTS.map((option) => (
              <Label key={option.key} htmlFor={`grant-${option.key}`} className="flex min-h-11 items-center gap-3 font-normal">
                <RadioGroupItem id={`grant-${option.key}`} value={option.key} />
                {option.label}
              </Label>
            ))}
          </RadioGroup>
        </fieldset>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="grant-reason" className="font-semibold">Motivo (obligatorio)</Label>
          <Textarea id="grant-reason" rows={3} maxLength={REASON_MAX} value={reason} onChange={(event) => setReason(event.target.value)} />
          <div className="text-right text-xs tabular-nums text-ink-faint">{reason.length}/{REASON_MAX}</div>
        </div>
        {error && <div role="alert" className="text-size-12 font-semibold text-danger">{error}</div>}
        <DialogFooter>
          <Button variant="outline" className="min-h-11" onClick={onClose}>Cancelar</Button>
          <Button className="min-h-11" loading={granting} onClick={confirm}>Habilitar</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

function ExceptionsTable({ items, onRevoke }) {
  return (
    <Table aria-label="Habilitaciones por deuda">
      <TableHeader>
        <TableRow>
          <TableHead scope="col">Habilita para</TableHead>
          <TableHead scope="col">Motivo</TableHead>
          <TableHead scope="col">Otorgada</TableHead>
          <TableHead scope="col">Estado</TableHead>
          <TableHead scope="col">Revocación</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {items.map((item) => (
          <TableRow key={item.id}>
            <TableCell>{DEBT_BLOCK_CONTEXT_LABELS[item.context]}</TableCell>
            <TableCell>{item.reason}</TableCell>
            <TableCell>
              {formatearFechaCorta(item.grantedAt)}
              {item.grantedByName ? ` · ${item.grantedByName}` : ''}
            </TableCell>
            <TableCell>
              <StatusPill tone={item.active ? 'success' : 'neutral'}>{item.active ? 'Vigente' : 'Revocada'}</StatusPill>
            </TableCell>
            <TableCell>
              {item.active ? (
                <Button
                  variant="outline"
                  className="min-h-11"
                  aria-label={`Revocar habilitación para ${DEBT_BLOCK_CONTEXT_LABELS[item.context].toLowerCase()}`}
                  onClick={() => onRevoke(item)}
                >
                  Revocar
                </Button>
              ) : (
                <span className="text-size-13 text-ink-faint">
                  {formatearFechaCorta(item.revokedAt)}
                  {item.revokedByName ? ` · ${item.revokedByName}` : ''}
                  {item.revokeReason ? ` · ${item.revokeReason}` : ''}
                </span>
              )}
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}

export function DebtBlockExceptionsSection({ studentId }) {
  const query = useDebtBlockExceptions(studentId);
  const grant = useGrantDebtBlockException(studentId);
  const revoke = useRevokeDebtBlockException(studentId);
  const [granting, setGranting] = useState(false);
  const [revoking, setRevoking] = useState(null);
  const [revokeError, setRevokeError] = useState('');

  async function handleGrant(payload) {
    try {
      await grant.mutateAsync(payload);
      toast.success('Habilitación registrada');
      setGranting(false);
      return true;
    } catch (error) {
      toast.error(GRANT_ERROR_MESSAGES[error?.code] ?? 'No se pudo registrar la habilitación. Intentá de nuevo.');
      return false;
    }
  }

  async function handleRevoke(reason) {
    try {
      await revoke.mutateAsync({ id: revoking.id, reason });
      toast.success('Habilitación revocada');
      setRevoking(null);
      setRevokeError('');
      return true;
    } catch (error) {
      setRevokeError(REVOKE_ERROR_MESSAGES[error?.code] ?? 'No se pudo revocar la habilitación. Intentá de nuevo.');
      return false;
    }
  }

  return (
    <Card className="flex flex-col gap-4 p-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-size-16 font-semibold text-ink">Habilitaciones por deuda</h2>
          <p className="text-size-13 text-ink-faint">Una habilitación rige hasta que se revoca y no cambia la deuda ni las inscripciones ya hechas.</p>
        </div>
        <Button className="min-h-11" onClick={() => setGranting(true)}>Habilitar excepción</Button>
      </div>
      {query.isLoading && <Skeleton rows={2} />}
      {query.isError && <LoadErrorState error={query.error} resource="las habilitaciones" onRetry={() => query.refetch()} bare />}
      {query.data && query.data.length === 0 && (
        <EmptyState title="Sin habilitaciones" description="El alumno no tiene habilitaciones por deuda." />
      )}
      {query.data && query.data.length > 0 && <ExceptionsTable items={query.data} onRevoke={setRevoking} />}
      <GrantDialog open={granting} onClose={() => setGranting(false)} onGrant={handleGrant} granting={grant.isPending} />
      <ModalMotivo
        open={revoking !== null}
        onClose={() => {
          setRevoking(null);
          setRevokeError('');
        }}
        onConfirmar={handleRevoke}
        confirmando={revoke.isPending}
        requerido
        showCounter
        titulo="¿Revocar la habilitación?"
        descripcion="El alumno vuelve a quedar sujeto al bloqueo por deuda. No se pierden las inscripciones ya hechas."
        placeholder="Motivo de la revocación"
        confirmarLabel="Revocar"
        mensajeRequerido="El motivo es obligatorio."
        errorMessage={revokeError}
      />
    </Card>
  );
}
