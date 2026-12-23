import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { DisabledReason } from '@/components/DisabledReason';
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
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Textarea } from '@/components/ui/textarea';
import { useTerminos } from '@/features/academic-structure';
import { useDebtBlockExceptions, useGrantDebtBlockException, useRevokeDebtBlockException } from '@/features/billing/hooks/useDebtBlock';
import { formatearFechaCorta } from '@/lib/avisos';
import { DEBT_BLOCK_CONTEXTS, DEBT_BLOCK_CONTEXT_LABELS } from './debtBlockLabels';

const REASON_MAX = 500;
const DIRECTOR_ROLE_BASES = ['director', 'subdirector'];

function isTermStillOpen(term) {
  return Boolean(term.endDate) && new Date(term.endDate) > new Date();
}

function termLabel(term) {
  return term.description ? `${term.description} (${term.year})` : String(term.year);
}

const GRANT_ERROR_MESSAGES = {
  DEBT_BLOCK_EXCEPTION_ALREADY_ACTIVE: 'El alumno ya tiene una habilitación vigente para esta inscripción.',
  DEBT_BLOCK_STUDENT_NOT_FOUND: 'No se encontró el alumno.',
  DEBT_BLOCK_EXCEPTION_TERM_ALREADY_ENDED: 'El período elegido ya terminó. Elegí otro.',
};

const REVOKE_BY_DIRECTOR_ONLY = 'La otorgó el Director o el Subdirector: solo ellos pueden revocarla.';

const REVOKE_ERROR_MESSAGES = {
  DEBT_BLOCK_EXCEPTION_ALREADY_REVOKED: 'La habilitación ya estaba revocada.',
  DEBT_BLOCK_EXCEPTION_NOT_FOUND: 'No se encontró la habilitación.',
  DEBT_BLOCK_EXCEPTION_GRANTED_BY_DIRECTOR: REVOKE_BY_DIRECTOR_ONLY,
};

function GrantDialog({ open, onClose, onGrant, granting }) {
  const termsQuery = useTerminos();
  const terms = (termsQuery.data ?? []).filter(isTermStillOpen);
  const [context, setContext] = useState(DEBT_BLOCK_CONTEXTS[0].key);
  const [termId, setTermId] = useState('');
  const [reason, setReason] = useState('');
  const [error, setError] = useState('');

  async function confirm() {
    if (!reason.trim()) {
      setError('El motivo es obligatorio.');
      return;
    }
    if (!termId) {
      setError('Elegí el período para el que rige la habilitación.');
      return;
    }
    const saved = await onGrant({ context, termId: Number(termId), reason: reason.trim() });
    if (saved) {
      setReason('');
      setTermId('');
      setError('');
    }
  }

  return (
    <Dialog open={open} onOpenChange={(value) => !value && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Habilitar excepción</DialogTitle>
          <DialogDescription>Vence cuando termina el período elegido. Si no sos ADMIN, queda como pedido para que lo apruebe.</DialogDescription>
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
          <Label htmlFor="grant-term" className="font-semibold">Período (obligatorio)</Label>
          <NativeSelect id="grant-term" value={termId} onChange={(event) => setTermId(event.target.value)}>
            <NativeSelectOption value="">Elegí un período</NativeSelectOption>
            {terms.map((term) => (
              <NativeSelectOption key={term.id} value={term.id}>{termLabel(term)}</NativeSelectOption>
            ))}
          </NativeSelect>
        </div>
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

function statusLabel(item) {
  if (item.active) {
    return 'Vigente';
  }
  return item.revokedAt ? 'Revocada' : 'Vencida';
}

function ExceptionsTable({ items, onRevoke, canRevokeDirectorGrants }) {
  return (
    <Table aria-label="Habilitaciones por deuda">
      <TableHeader>
        <TableRow>
          <TableHead scope="col">Habilita para</TableHead>
          <TableHead scope="col">Motivo</TableHead>
          <TableHead scope="col">Otorgada</TableHead>
          <TableHead scope="col">Vence</TableHead>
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
            <TableCell>{item.expiresAt ? formatearFechaCorta(item.expiresAt) : '—'}</TableCell>
            <TableCell>
              <StatusPill tone={item.active ? 'success' : 'neutral'}>{statusLabel(item)}</StatusPill>
            </TableCell>
            <TableCell>
{item.active ? (
  <DisabledReason reason={item.grantedByDirector && !canRevokeDirectorGrants ? REVOKE_BY_DIRECTOR_ONLY : null}>
    <Button
      variant="outline"
      className="min-h-11"
      disabled={item.grantedByDirector && !canRevokeDirectorGrants}
      aria-label={`Revocar habilitación para ${DEBT_BLOCK_CONTEXT_LABELS[item.context].toLowerCase()}`}
      onClick={() => onRevoke(item)}
    >
      Revocar
    </Button>
  </DisabledReason>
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

export function DebtBlockExceptionsSection({ studentId, roleBase }) {
  const canRevokeDirectorGrants = DIRECTOR_ROLE_BASES.includes(roleBase);
  const query = useDebtBlockExceptions(studentId);
  const grant = useGrantDebtBlockException(studentId);
  const revoke = useRevokeDebtBlockException(studentId);
  const [granting, setGranting] = useState(false);
  const [revoking, setRevoking] = useState(null);
  const [revokeError, setRevokeError] = useState('');

  async function handleGrant(payload) {
    try {
      const result = await grant.mutateAsync(payload);
      toast.success(result?.authorizationRequestId != null ? 'Pedido enviado al ADMIN' : 'Habilitación registrada');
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
          <p className="text-size-13 text-ink-faint">Una habilitación vence con el período para el que se otorga y no cambia la deuda ni las inscripciones ya hechas. Un pedido de un delegado lo aprueba el ADMIN.</p>
        </div>
        <Button className="min-h-11" onClick={() => setGranting(true)}>Habilitar excepción</Button>
      </div>
      {query.isLoading && <Skeleton rows={2} />}
      {query.isError && <LoadErrorState error={query.error} resource="las habilitaciones" onRetry={() => query.refetch()} bare />}
      {query.data && query.data.length === 0 && (
        <EmptyState title="Sin habilitaciones" description="El alumno no tiene habilitaciones por deuda." />
      )}
      {query.data && query.data.length > 0 && <ExceptionsTable items={query.data} onRevoke={setRevoking} canRevokeDirectorGrants={canRevokeDirectorGrants} />}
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
