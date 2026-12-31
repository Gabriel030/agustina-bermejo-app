import { useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { LogOut } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { WithdrawEnrollmentDialog } from '@/features/identity';
import {
  WITHDRAWAL_HISTORY_PAGE_SIZE,
  useConfirmCourseWithdrawalRequest,
  useCourseWithdrawalHistory,
  usePendingCourseWithdrawalRequests,
  useRejectCourseWithdrawalRequest,
} from '@/features/enrollment/hooks/useCourseWithdrawalRequests';
import { useCan } from '@/hooks/useCan';
import { formatearFecha } from '@/lib/comisiones';
import { isInlineError } from '@/lib/enrollmentChanges';

const TABS = [
  { id: 'pendientes', label: 'Pendientes' },
  { id: 'historial', label: 'Historial' },
];

const OUTCOMES = {
  CONFIRMED: { label: 'Confirmada', tone: 'success' },
  REJECTED: { label: 'Rechazada', tone: 'danger' },
  CANCELLED: { label: 'Cancelada por el alumno', tone: 'neutral' },
};

const REASON_LIMIT = 500;

function textColumn(id, header, accessorFn, meta) {
  return {
    id,
    header,
    accessorFn,
    meta,
    cell: ({ getValue }) => <span className="whitespace-normal text-size-13 text-ink">{getValue() || '—'}</span>,
  };
}

const STUDENT_COLUMN = {
  id: 'student',
  header: 'Alumno',
  accessorFn: (request) => request.studentName,
  meta: { stickyStart: true, cardTitle: true, headerClassName: 'min-w-[180px]' },
  cell: ({ row }) => (
    <span className="whitespace-normal font-heading text-size-14 font-semibold leading-tight text-ink">{row.original.studentName}</span>
  ),
};

const COURSE_COLUMN = textColumn('course', 'Curso', (request) => request.courseName);

function pendingColumns({ canDecide, onConfirm, onReject }) {
  const columns = [
    STUDENT_COLUMN,
    COURSE_COLUMN,
    textColumn('requestedAt', 'Pedido', (request) => formatearFecha(request.requestedAt)),
    textColumn('reason', 'Motivo', (request) => request.reason),
  ];
  if (!canDecide) return columns;
  return [
    ...columns,
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      meta: { cardAction: true },
      cell: ({ row }) => (
        <div className="flex flex-wrap justify-end gap-2">
          <Button
            variant="primary"
            className="min-h-11"
            aria-label={`Confirmar la baja de ${row.original.studentName}`}
            onClick={() => onConfirm(row.original)}
          >
            Confirmar
          </Button>
          <Button
            variant="outline"
            className="min-h-11"
            aria-label={`Rechazar el pedido de ${row.original.studentName}`}
            onClick={() => onReject(row.original)}
          >
            Rechazar
          </Button>
        </div>
      ),
    },
  ];
}

const HISTORY_COLUMNS = [
  STUDENT_COLUMN,
  COURSE_COLUMN,
  textColumn('resolvedAt', 'Resuelto', (request) => formatearFecha(request.resolvedAt)),
  {
    id: 'status',
    header: 'Resultado',
    accessorFn: (request) => request.status,
    cell: ({ row }) => {
      const outcome = OUTCOMES[row.original.status] ?? { label: row.original.status, tone: 'neutral' };
      return <StatusPill tone={outcome.tone}>{outcome.label}</StatusPill>;
    },
  },
].map((column) => ({ ...column, enableSorting: false }));

function confirmTarget(request) {
  if (!request) return null;
  const waiting = request.waitingCount;
  return {
    kind: 'withdraw-course',
    id: request.id,
    name: `${request.studentName} · ${request.courseName}. Pedido el ${formatearFecha(request.requestedAt)}.`,
    enrollmentDate: request.enrollmentDate,
    initialReason: request.reason ?? '',
    notice:
      waiting > 0
        ? `Se libera un lugar: hay ${waiting === 1 ? '1 persona' : `${waiting} personas`} en lista de espera.`
        : null,
  };
}

function RejectDialog({ request, pending, serverError, onClose, onConfirm }) {
  const [reason, setReason] = useState('');
  return (
    <Dialog open onOpenChange={(open) => !open && !pending && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Rechazar el pedido</DialogTitle>
          <DialogDescription>{`${request.studentName} · ${request.courseName}`}</DialogDescription>
        </DialogHeader>
        <div className="flex flex-col gap-1">
          <Label htmlFor="withdrawal-rejection-reason">Motivo para el alumno (obligatorio)</Label>
          <Textarea
            id="withdrawal-rejection-reason"
            rows={3}
            maxLength={REASON_LIMIT}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
          />
        </div>
        {serverError && (
          <div role="alert" className="text-size-12 font-semibold text-danger">
            {serverError}
          </div>
        )}
        <DialogFooter>
          <Button variant="outline" disabled={pending} onClick={onClose}>
            Cancelar
          </Button>
          <Button variant="primary" loading={pending} disabled={!reason.trim()} onClick={() => onConfirm(reason.trim())}>
            Rechazar pedido
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

function matchesSearch(request, term) {
  const needle = term.trim().toLowerCase();
  if (!needle) return true;
  return [request.studentName, request.courseName].some((value) => value.toLowerCase().includes(needle));
}

function PendingList({ courseId, onShowAll }) {
  const pending = usePendingCourseWithdrawalRequests(courseId);
  const canDecide = useCan('enrollment.withdraw_enrollment');
  const confirmation = useConfirmCourseWithdrawalRequest();
  const rejection = useRejectCourseWithdrawalRequest();
  const [search, setSearch] = useState('');
  const [confirming, setConfirming] = useState(null);
  const [rejecting, setRejecting] = useState(null);
  const [serverError, setServerError] = useState(null);

  const columns = useMemo(
    () =>
      pendingColumns({
        canDecide,
        onConfirm: (request) => {
          setServerError(null);
          setConfirming(request);
        },
        onReject: (request) => {
          setServerError(null);
          setRejecting(request);
        },
      }),
    [canDecide],
  );
  const all = useMemo(() => pending.data ?? [], [pending.data]);
  const visible = useMemo(() => all.filter((request) => matchesSearch(request, search)), [all, search]);

  function close() {
    setConfirming(null);
    setRejecting(null);
    setServerError(null);
  }

  function handlers(message) {
    return {
      onSuccess: () => {
        toast.success(message);
        close();
      },
      onError: (error) => {
        if (isInlineError(error)) {
          setServerError(describeError(error).message);
          return;
        }
        toast.error(describeError(error).message);
        close();
      },
    };
  }

  if (pending.isError && pending.error?.status === 403) {
    return <LoadErrorState bare distinguishForbidden error={pending.error} resource="los pedidos de baja" />;
  }

  return (
    <div className="flex flex-col gap-3">
      {courseId && (
        <div className="flex flex-wrap items-center gap-3 text-size-13 text-ink-soft">
          <span>Ves solo los pedidos de un curso.</span>
          <Button variant="outline" className="min-h-11" onClick={onShowAll}>
            Ver todos
          </Button>
        </div>
      )}
      <TableToolbar
        search={search}
        onSearchChange={setSearch}
        searchLabel="Buscar pedidos de baja"
        searchPlaceholder="Buscar por alumno o curso"
      />
      <DataTable
        columns={columns}
        data={pending.isLoading || pending.isError ? pending.data : visible}
        getRowId={(request) => String(request.id)}
        minWidth={760}
        caption="Pedidos de baja de curso pendientes"
        isLoading={pending.isLoading}
        isError={pending.isError}
        onRetry={pending.refetch}
        errorMessage="No pudimos cargar los pedidos de baja"
        emptyState={
          search.trim() ? (
            <EmptyState variant="filtered" title="Ningún pedido coincide" description="Probá con otro nombre o curso." />
          ) : (
            <EmptyState icon={LogOut} title="No hay pedidos de baja" description="Cuando un alumno pida la baja de un curso, aparece acá." />
          )
        }
      />
      {!canDecide && (
        <p className="text-size-13 text-ink-soft">
          Podés ver los pedidos. Confirmarlos requiere el permiso de dar de baja inscripciones.
        </p>
      )}
      <WithdrawEnrollmentDialog
        key={confirming ? confirming.id : 'confirm-none'}
        target={confirmTarget(confirming)}
        onClose={close}
        onConfirm={({ reason, effectiveDate }) =>
          confirmation.mutate({ requestId: confirming?.id, reason, effectiveDate }, handlers('Curso dado de baja'))
        }
        pending={confirmation.isPending}
        serverError={serverError}
      />
      {rejecting && (
        <RejectDialog
          key={rejecting.id}
          request={rejecting}
          pending={rejection.isPending}
          serverError={serverError}
          onClose={close}
          onConfirm={(reason) => rejection.mutate({ requestId: rejecting?.id, reason }, handlers('Pedido rechazado'))}
        />
      )}
    </div>
  );
}

function HistoryList() {
  const [page, setPage] = useState(1);
  const history = useCourseWithdrawalHistory(page - 1);
  const totalPages = Math.max(1, Math.ceil((history.data?.totalElements ?? 0) / WITHDRAWAL_HISTORY_PAGE_SIZE));

  if (history.isError && history.error?.status === 403) {
    return <LoadErrorState bare distinguishForbidden error={history.error} resource="el historial" />;
  }

  return (
    <DataTable
      manual
      columns={HISTORY_COLUMNS}
      data={history.data?.items}
      getRowId={(request) => String(request.id)}
      minWidth={700}
      caption="Historial de pedidos de baja de curso"
      isLoading={history.isLoading}
      isFetching={history.isFetching && !history.isLoading}
      isError={history.isError}
      onRetry={history.refetch}
      errorMessage="No pudimos cargar el historial"
      sorting={[]}
      onSortingChange={() => {}}
      pagination={{ page, totalPages, totalCount: history.data?.totalElements ?? 0 }}
      onPageChange={setPage}
      emptyState={<EmptyState title="Todavía no hay pedidos resueltos" description="Los confirmados, rechazados y cancelados quedan acá." />}
    />
  );
}

export function BajasDeCurso() {
  const [params, setParams] = useSearchParams();
  const tab = params.get('tab') === 'historial' ? 'historial' : 'pendientes';
  const courseId = params.get('courseId');
  const pending = usePendingCourseWithdrawalRequests(null);
  const history = useCourseWithdrawalHistory(0);
  const counts = { pendientes: pending.data?.length, historial: history.data?.totalElements };

  return (
    <PageContainer title="Bajas de curso" description="Alumnos que piden darse de baja de un curso. La inscripción sigue hasta que confirmes.">
      <KpiSegmentedGroup label="Ver pedidos">
        {TABS.map((option) => (
          <KpiFilterChip
            key={option.id}
            variant="segmented"
            label={option.label}
            count={counts[option.id] ?? '–'}
            pressed={tab === option.id}
            onClick={() => setParams(option.id === 'historial' ? { tab: 'historial' } : {}, { replace: true })}
          />
        ))}
      </KpiSegmentedGroup>
      {tab === 'pendientes' ? <PendingList courseId={courseId} onShowAll={() => setParams({}, { replace: true })} /> : <HistoryList />}
    </PageContainer>
  );
}
