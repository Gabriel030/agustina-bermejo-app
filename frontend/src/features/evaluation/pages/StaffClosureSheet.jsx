import { useCallback, useState } from 'react';
import { Link, useLocation, useParams, useSearchParams } from 'react-router-dom';
import { BookOpen } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { BackLink } from '@/components/BackLink';
import { PageContainer } from '@/components/PageContainer';
import { PageTitle } from '@/components/PageTitle';
import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Notice } from '@/components/Notice';
import { LoadErrorState } from '@/components/LoadErrorState';
import { describeError } from '@/api/describeError';
import { formatearFecha } from '@/lib/comisiones';
import { Button } from '@/components/ui/button';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useRoleBasePath } from '@/features/academic-structure';
import {
  useApproveClosure,
  useExportClosure,
  useGrantClosureException,
  useClosureSheet,
  useReopenClosure,
  useRevokeClosureException,
} from '../hooks/useClosureSheet';
import { closureBackTarget } from '../lib/closureList';
import { CLOSURE_STATUS, STAFF_STATUS_DESCRIPTION, activeStudents, columnLabel, pendingEvaluationsOf, toggleResultKpi, unpublishedColumns, withdrawnCount } from '../lib/closureSheet';
import { ClosureActionBar } from '../components/ClosureActionBar';
import { ClosurePendingPublicationNotice } from '../components/ClosurePendingPublicationNotice';
import { ClosureNoAbsenceLimitNotice } from '../components/ClosureNoAbsenceLimitNotice';
import { ClosureRoundingLine } from '../components/ClosureRoundingLine';
import { ClosureExportMenu } from '../components/ClosureExportMenu';
import { ClosurePrerequisitesSheet } from '../components/ClosurePrerequisitesSheet';
import { ClosureRowActions } from '../components/ClosureRowActions';
import { ClosureSheetTable } from '../components/ClosureSheetTable';
import { ClosureSummaryCards } from '../components/ClosureSummaryCards';

async function runWithToast(action, successMessage, onPendingPublication) {
  try {
    await action();
    onPendingPublication?.(null);
    toast.success(successMessage);
    return true;
  } catch (err) {
    toast.error(describeError(err).message);
    const evaluations = pendingEvaluationsOf(err);
    onPendingPublication?.(evaluations);
    return evaluations !== null;
  }
}

function ReportLine({ sheet }) {
  if (sheet.status !== 'CLOSED' || !sheet.reportNumber) return null;
  return (
    <p className="text-size-14 font-semibold text-ink">
      Acta {sheet.reportNumber} · versión {sheet.reportVersion}
      {sheet.book ? ` · Libro ${sheet.book}` : ''}
      {sheet.folio ? ` · Folio ${sheet.folio}` : ''}
    </p>
  );
}

export function StaffClosureSheet({ role }) {
  const { sectionId } = useParams();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const kind = searchParams.get('type') === 'COURSE' ? 'COURSE' : 'PROGRAM';
  const { data: sheet, isLoading, isError, error, refetch } = useClosureSheet(sectionId, kind);
  const approve = useApproveClosure(sectionId, kind);
  const reopen = useReopenClosure(sectionId, kind);
  const grant = useGrantClosureException(sectionId, kind);
  const revoke = useRevokeClosureException(sectionId, kind);
  const exportClosure = useExportClosure(sheet?.closureId);
  const [columnFilters, setColumnFilters] = useState([]);
  const [prerequisitesFor, setPrerequisitesFor] = useState(null);
  const [pendingPublication, setPendingPublication] = useState(null);
  const closePrerequisites = useCallback(() => setPrerequisitesFor(null), []);
  const back = closureBackTarget(role, location.state?.from);
  const basePath = useRoleBasePath();
  const { permissionCodes } = useMyPermissions();
  const canReadClassBook = permissionCodes?.has('attendance.read_section') ?? false;
  const classBookPath = `${basePath}/libro-de-temas/${sectionId}${kind === 'COURSE' ? '?type=COURSE' : ''}`;
  const canManageExceptions = permissionCodes?.has('evaluation.manage_closure_exceptions') ?? false;
  const mutationPending = approve.isPending || reopen.isPending || grant.isPending || revoke.isPending;

  const renderRowActions = useCallback(
    (row) => (
      <ClosureRowActions
        row={row}
        sheet={sheet}
        pending={grant.isPending || revoke.isPending}
        onGrant={(target, reason) => runWithToast(() => grant.mutateAsync({ enrollmentId: target.enrollmentId, reason }), 'Registramos la excepción.')}
        onRevoke={(target) => runWithToast(() => revoke.mutateAsync({ enrollmentId: target.enrollmentId }), 'Quitamos la excepción.')}
      />
    ),
    [sheet, grant, revoke],
  );
  const rowActions = canManageExceptions ? renderRowActions : null;

  if (isLoading) {
    return (
      <PageContainer>
        <Skeleton className="h-10" />
        <Skeleton className="h-64" />
      </PageContainer>
    );
  }

  if (isError) {
    return (
      <PageContainer>
        <LoadErrorState error={error} onRetry={refetch} resource="el cierre de la comisión" />
      </PageContainer>
    );
  }

  const status = CLOSURE_STATUS[sheet.status] ?? { label: sheet.status, tone: 'neutral' };
  const pendingColumns = unpublishedColumns(sheet);
  const pendingCount = sheet.summary.pending;
  const bajas = withdrawnCount(sheet);
  const showDraftBanner = pendingColumns.length > 0 && sheet.status !== 'CLOSED';

  return (
    <PageContainer>
      <div className="flex flex-col gap-2">
        <BackLink to={back.to} label={back.label} />
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-3">
            <PageTitle>Cierre de comisión</PageTitle>
            <StatusPill tone={status.tone}>{status.label}</StatusPill>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {canReadClassBook && (
              <Button variant="outline" className="min-h-11 md:min-h-8" asChild>
                <Link to={classBookPath}>
                  <BookOpen className="size-4" aria-hidden="true" /> Libro de temas
                </Link>
              </Button>
            )}
            <ClosureExportMenu
              closed={sheet.status === 'CLOSED'}
              pending={exportClosure.isPending}
              onExport={(format) => runWithToast(async () => exportClosure.mutateAsync(format), 'Exportamos el archivo.')}
            />
          </div>
        </div>
        <p className="text-size-14 text-ink-soft">
          {[sheet.subjectName, sheet.sectionName, sheet.code, sheet.programName, sheet.termLabel].filter(Boolean).join(' · ')}
          {sheet.termEndDate ? ` (cierra ${formatearFecha(sheet.termEndDate)})` : ''}
        </p>
        <p className="text-size-12 text-ink-faint">{STAFF_STATUS_DESCRIPTION[sheet.status]}</p>
        <ReportLine sheet={sheet} />
        <ClosureRoundingLine sheet={sheet} />
      </div>

      {showDraftBanner && (
        <Notice tone="warning" title={`Falta publicar: ${pendingColumns.map(columnLabel).join(', ')}.`}>
          Hasta publicarlo, {pendingCount} {pendingCount === 1 ? 'alumno queda Pendiente' : 'alumnos quedan Pendientes'} y no se puede cerrar el acta.
        </Notice>
      )}

      <ClosurePendingPublicationNotice evaluations={pendingPublication} />

      {sheet.status !== 'CLOSED' && <ClosureNoAbsenceLimitNotice sheet={sheet} />}

      <div className="flex flex-col gap-2">
        <p className="text-size-12 text-ink-faint">
          Resumen sobre los {activeStudents(sheet).length} alumnos activos de la comisión ({bajas} {bajas === 1 ? 'baja no cuenta' : 'bajas no cuentan'}). Tocá una tarjeta para filtrar la planilla.
        </p>
        <ClosureSummaryCards summary={sheet.summary} columnFilters={columnFilters} onToggle={(key) => setColumnFilters((current) => toggleResultKpi(current, key))} />
      </div>

      <Card className="flex flex-col gap-3 p-4">
        <h2 className="font-heading text-size-15 font-semibold text-ink">
          Alumnos <span className="font-normal text-ink-faint">{activeStudents(sheet).length}</span>
        </h2>
        <ClosureSheetTable
          sheet={sheet}
          columnFilters={columnFilters}
          onColumnFiltersChange={setColumnFilters}
          onOpenPrerequisites={setPrerequisitesFor}
          detail
          rowActions={rowActions}
        />
        <p className="text-size-12 text-ink-faint md:hidden">Deslizá para ver más columnas. El nombre queda fijo. El guion (—) en una nota significa sin publicar o sin recuperatorio.</p>
        <p className="text-size-12 text-ink-faint">Vista con detalle: el legajo muestra qué documento falta. Nunca se muestran importes: el detalle de pagos está en Facturación.</p>
      </Card>

      <ClosureActionBar
        role={role}
        sheet={sheet}
        pending={mutationPending}
        onApprove={(body) =>
          runWithToast(
            () => approve.mutateAsync(body),
            'Cerraste el acta.',
            setPendingPublication,
          )
        }
        onReopen={(reason) => runWithToast(() => reopen.mutateAsync({ reason }), 'Reabriste el cierre.')}
      />

      <ClosurePrerequisitesSheet closureId={sheet.closureId} student={prerequisitesFor} subjectName={sheet.subjectName} onClose={closePrerequisites} />
    </PageContainer>
  );
}
