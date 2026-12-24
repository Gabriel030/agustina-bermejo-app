import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarClock, Download, TriangleAlert } from 'lucide-react';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { useMyModules } from '@/hooks/useMyModules';
import { useOwnCertificateException } from '../hooks/useOwnCertificateException';
import { useProcedureEligibility } from '../hooks/useStudentProcedures';
import { DEBT_LINE_STATES, OWN_EXCEPTION_PROCEDURE_TYPE, REQUESTABLE_STATES, isDebtReason, ownExceptionStateOf } from '../lib/ownCertificateException';
import { isInformativeReason, reasonActionOf } from '../lib/procedures';
import { ExceptionStatusLine } from './ExceptionStatusLine';
import { RequestCertificateExceptionDialog } from './RequestCertificateExceptionDialog';

function ReasonLine({ reason, carreraId, billingEnabled, onShowApproved }) {
  const informative = isInformativeReason(reason);
  const Icon = informative ? CalendarClock : TriangleAlert;
  const action = reasonActionOf(reason, { carreraId, billingEnabled });
  return (
    <span className={`flex flex-wrap items-center gap-1.5 text-size-14 ${informative ? 'text-ink-soft' : 'font-semibold text-warning'}`}>
      <Icon aria-hidden="true" className="size-3.5 shrink-0" />
      <span>{reason.message}</span>
      {action?.to && (
        <Link to={action.to} className="font-semibold text-primary hover:underline">
          {action.label}
        </Link>
      )}
      {action?.section && (
        <Button variant="text" size="inline" className="font-semibold" onClick={() => onShowApproved()}>
          {action.label}
        </Button>
      )}
    </span>
  );
}

export function ProcedureRow({ procedure, carreraId, onOpen, onShowApproved }) {
  const { billingEnabled } = useMyModules();
  const { data, isLoading, isError, refetch } = useProcedureEligibility(procedure.type, { enrollmentId: carreraId });
  const Icon = procedure.icon;
  const eligible = data?.eligible === true;
  const reasons = data?.reasons ?? [];
  const blockedByDebt = procedure.type === OWN_EXCEPTION_PROCEDURE_TYPE && reasons.some(isDebtReason);
  const exceptionQuery = useOwnCertificateException(carreraId, { enabled: blockedByDebt });
  const exceptionState = ownExceptionStateOf({
    exception: exceptionQuery.data,
    isLoading: exceptionQuery.isLoading,
    isError: exceptionQuery.isError,
  });
  const approvedByException = blockedByDebt && exceptionState === 'approved';
  const generable = eligible || approvedByException;
  const visibleReasons = blockedByDebt && !DEBT_LINE_STATES.includes(exceptionState) ? reasons.filter((reason) => !isDebtReason(reason)) : reasons;
  const [requesting, setRequesting] = useState(false);
  const pendingStatusRef = useRef(null);
  const focusPendingOnArrival = useRef(false);

  useEffect(() => {
    if (exceptionState === 'pending' && focusPendingOnArrival.current) {
      pendingStatusRef.current?.focus();
      focusPendingOnArrival.current = false;
    }
  }, [exceptionState]);

  if (isLoading) {
    return (
      <li>
        <Skeleton className="h-[68px]" />
      </li>
    );
  }

  function handleRequested() {
    focusPendingOnArrival.current = true;
    setRequesting(false);
  }

  return (
    <li className="flex flex-wrap items-center gap-3 px-4 py-3.5">
      <span
        className={`grid size-9 shrink-0 place-items-center rounded-card ${generable ? 'bg-accent-soft text-primary' : 'bg-muted text-ink-faint'}`}
      >
        <Icon aria-hidden="true" className="size-[18px]" />
      </span>
      <div className="flex min-w-[200px] flex-1 flex-col gap-0.5">
        <span className="font-semibold text-ink">{procedure.title}</span>
        <span className="text-size-14 text-ink-soft">{eligible && data.summary ? data.summary : procedure.description}</span>
        {isError && (
          <span className="flex flex-wrap items-center gap-1.5 text-size-14 font-semibold text-warning">
            <TriangleAlert aria-hidden="true" className="size-3.5" />
            No pudimos revisar si podés generarla.
            <Button variant="text" size="inline" className="font-semibold" onClick={() => refetch()}>
              Reintentar
            </Button>
          </span>
        )}
        {data &&
          !eligible &&
          visibleReasons.map((reason) => (
            <ReasonLine
              key={reason.code}
              reason={reason}
              carreraId={carreraId}
              billingEnabled={billingEnabled}
              onShowApproved={onShowApproved}
            />
          ))}
        {blockedByDebt && (
          <ExceptionStatusLine
            state={exceptionState}
            exception={exceptionQuery.data}
            statusRef={pendingStatusRef}
            onRetry={() => exceptionQuery.refetch()}
          />
        )}
      </div>
      {generable && (
        <Button variant="primary" className="w-full sm:w-auto" onClick={() => onOpen(procedure.type)}>
          <Download aria-hidden="true" />
          Generar
        </Button>
      )}
      {blockedByDebt && REQUESTABLE_STATES.includes(exceptionState) && (
        <Button variant="outline" className="w-full sm:w-auto" onClick={() => setRequesting(true)}>
          {exceptionState === 'none' ? 'Pedir excepción' : 'Pedir de nuevo'}
        </Button>
      )}
      {requesting && (
        <RequestCertificateExceptionDialog enrollmentId={carreraId} onClose={() => setRequesting(false)} onRequested={handleRequested} />
      )}
    </li>
  );
}
