import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { ModalMotivo } from '@/components/ModalMotivo';
import { UnavailableRequestState } from '@/components/director/UnavailableRequestState';
import { GraduationDebtCard } from '@/features/graduation/components/GraduationDebtCard';
import {
  useEgreso,
  useGraduationDebtSummary,
  useRechazarEgreso,
  useVerificarDeudaEgreso,
} from '@/features/graduation/hooks/useGraduation';
import {
  GRADUATION_VERIFICATION_TRAY,
  isPendingDebtFailure,
  verificationStatusLabel,
} from '@/features/graduation/lib/graduationVerification';
import { formatMoney } from '@/lib/billing';
import { formatearFecha } from '@/lib/comisiones';
import { ageLabel, decisionErrorMessage, isAlreadyDecided, MIN_REJECTION_REASON_LENGTH } from '@/lib/aprobaciones';

function Field({ label, children }) {
  return (
    <div className="flex flex-col gap-1">
      <dt className="text-size-12 text-ink-faint">{label}</dt>
      <dd className="text-size-14 font-medium text-ink">{children}</dd>
    </div>
  );
}

function ResultBanner({ outcome, summary, studentId }) {
  if (outcome === 'verified') {
    return (
      <Notice tone="success" className="rounded-control px-4 py-3 text-size-13-5 font-medium">
        <b>Deuda verificada.</b> La solicitud pasó al Director para su decisión.
      </Notice>
    );
  }
  if (outcome === 'debt') {
    return (
      <Notice tone="danger" className="flex flex-wrap items-center gap-3 rounded-control px-4 py-3 text-size-13-5 font-medium">
        <span>
          <b>No se puede verificar:</b> el alumno tiene deuda pendiente
          {summary?.totalDue ? ` por ${formatMoney(summary.totalDue)}` : ''}. La solicitud sigue por verificar.
        </span>
        <Button asChild size="sm" variant="outline">
          <Link to={`/administrativo/alumnos/${studentId}?view=financiero`}>Ir al Financiero del alumno</Link>
        </Button>
      </Notice>
    );
  }
  return null;
}

export function AdministrativoEgresoDetalle() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data: graduation, isLoading, isError, error, refetch } = useEgreso(id);
  const isActionable = graduation?.status === 'REQUESTED';
  const summaryQuery = useGraduationDebtSummary(isActionable ? id : null);
  const verify = useVerificarDeudaEgreso(id);
  const reject = useRechazarEgreso(id);
  const [outcome, setOutcome] = useState(null);
  const [rejectOpen, setRejectOpen] = useState(false);

  if (isError) {
    return (
      <UnavailableRequestState
        error={error}
        backTo={GRADUATION_VERIFICATION_TRAY}
        backLabel="Egresos por verificar"
        onRetry={refetch}
      />
    );
  }

  if (isLoading || !graduation) {
    return (
      <PageContainer>
        <Skeleton className="h-10 w-64" />
        <Skeleton className="h-40" />
      </PageContainer>
    );
  }

  const pill = verificationStatusLabel(outcome === 'verified' ? 'ADMIN_VERIFIED' : graduation.status);
  const readOnly = !isActionable || outcome === 'verified';
  const busy = verify.isPending || reject.isPending;

  async function handleVerify() {
    setOutcome(null);
    try {
      await verify.mutateAsync();
      setOutcome('verified');
      toast.success('Deuda verificada. Pasó al Director.');
    } catch (failure) {
      if (isPendingDebtFailure(failure)) {
        setOutcome('debt');
        summaryQuery.refetch();
      } else if (isAlreadyDecided(failure)) {
        toast.error('Otra persona ya resolvió esta solicitud.');
        refetch();
      } else {
        toast.error('No se pudo verificar la deuda. Probá de nuevo.');
      }
    }
  }

  async function handleReject(reason) {
    try {
      await reject.mutateAsync(reason);
      setRejectOpen(false);
      toast.success('Egreso rechazado');
      navigate(GRADUATION_VERIFICATION_TRAY);
      return true;
    } catch (failure) {
      toast.error(decisionErrorMessage(failure));
      if (isAlreadyDecided(failure)) {
        setRejectOpen(false);
        refetch();
      }
      return false;
    }
  }

  return (
    <PageContainer
      back={{ to: GRADUATION_VERIFICATION_TRAY, label: 'Egresos por verificar' }}
      title={graduation.studentName}
      description={
        <span className="flex flex-col items-start gap-1.5">
          <span>{graduation.programName}</span>
          <StatusPill tone={pill.tone}>{pill.label}</StatusPill>
        </span>
      }
    >
      <div role="status" aria-live="polite">
        <ResultBanner outcome={outcome} summary={summaryQuery.data} studentId={graduation.studentId} />
      </div>

      {isActionable && summaryQuery.data && !summaryQuery.data.mustCheckDebt && (
        <Notice tone="neutral" className="rounded-control px-4 py-3 text-size-13-5 font-medium">
          El control de deuda está desactivado en este instituto: la verificación no revisa cuotas.
        </Notice>
      )}

      <Card className="p-4">
        <dl className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <Field label="Alumno">{graduation.studentName}</Field>
          <Field label="Carrera">{graduation.programName}</Field>
          <Field label="Solicitado">
            {formatearFecha(graduation.requestedAt) ?? '—'}
            {ageLabel(graduation.requestedAt) ? ` · ${ageLabel(graduation.requestedAt)}` : ''}
          </Field>
        </dl>
      </Card>

      {isActionable && (
        <GraduationDebtCard
          summary={summaryQuery.data}
          isLoading={summaryQuery.isLoading}
          isError={summaryQuery.isError}
          onRetry={summaryQuery.refetch}
          financeAction={
            <Button asChild size="sm" variant="outline" className="w-fit">
              <Link to={`/administrativo/alumnos/${graduation.studentId}?view=financiero`}>Ir al Financiero del alumno</Link>
            </Button>
          }
        />
      )}

      {graduation.status === 'REJECTED' && graduation.rejectionReason && (
        <div className="text-size-13 font-semibold text-danger-ink">
          Motivo del rechazo: &ldquo;{graduation.rejectionReason}&rdquo;
        </div>
      )}

      {!readOnly && (
        <div className="flex flex-wrap items-center gap-3">
          <Button variant="primary" disabled={verify.isPending} onClick={handleVerify}>
            {verify.isPending ? 'Verificando…' : 'Verificar deuda'}
          </Button>
          <Button variant="outline" disabled={busy} onClick={() => setRejectOpen(true)}>Rechazar egreso</Button>
          <span className="text-size-12 text-ink-faint">Verificar no se puede deshacer.</span>
        </div>
      )}

      <ModalMotivo
        open={rejectOpen}
        onClose={() => setRejectOpen(false)}
        confirmando={reject.isPending}
        requerido
        minLength={MIN_REJECTION_REASON_LENGTH}
        titulo="Rechazar egreso"
        descripcion="El alumno va a ver el motivo. Esta acción no se puede deshacer."
        onConfirmar={handleReject}
      />
    </PageContainer>
  );
}
