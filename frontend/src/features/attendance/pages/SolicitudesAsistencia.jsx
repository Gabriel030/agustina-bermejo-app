import { useState } from 'react';
import { Paperclip, TriangleAlert, Undo2 } from 'lucide-react';
import { useSearchParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { apiFetchBlob } from '@/api/client';
import { describeError } from '@/api/describeError';
import { PageContainer } from '@/components/PageContainer';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { ModalMotivo } from '@/components/ModalMotivo';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { STANDARD_PAGE_SIZE, TALL_ROW_PAGE_SIZE } from '@/lib/pagination';
import { cn } from '@/lib/utils';
import { useAprobarSolicitud, useRechazarSolicitud, useSolicitudesPendientes } from '@/features/attendance/hooks/useSolicitudesAsistencia';
import {
  JUSTIFICATIONS_PAGE_SIZE,
  useAprobarJustificacion,
  useJustificacionesPendientes,
  useRechazarJustificacion,
} from '@/features/attendance/hooks/useJustificacionesAsistencia';
import {
  RESOLVED_PAGE_SIZE,
  useResolvedAttendanceRequests,
  useResolvedJustifications,
  useRevertAttendanceDecision,
  useRevertJustificationDecision,
} from '@/features/attendance/hooks/useResolvedAttendanceRequests';
import { formatDayKey, revertDialogCopy } from '@/features/attendance/lib/attendanceDecisionRevert';
import { requestAge } from '@/features/attendance/lib/requestAge';

const ESTADO_LABEL = { PRESENT: 'Presente', LATE: 'Tarde', ABSENT: 'Ausente', JUSTIFICATION_PENDING: 'Justificación pendiente', JUSTIFIED: 'Justificada' };
const MIN_REJECTION_REASON_LENGTH = 10;
const SECTIONS = [
  { value: 'pending', label: 'Pendientes' },
  { value: 'resolved', label: 'Resueltas' },
];

const KIND_LABEL = { correction: 'Corrección', justification: 'Justificación' };
const TYPE_FILTER_BY_PARAM = { correcciones: KIND_LABEL.correction, justificaciones: KIND_LABEL.justification };

const RESOLVED_EMPTY = {
  title: 'Todavía no hay solicitudes resueltas',
  description: 'Las solicitudes que apruebes o rechacen aparecen acá.',
};

const RESULT_PILL = {
  APPROVED: { tone: 'success', label: 'Aprobada', verb: 'Aprobada' },
  REJECTED: { tone: 'danger', label: 'Rechazada', verb: 'Rechazada' },
};

async function openJustificationAttachment(attendanceId) {
  const preview = window.open('', '_blank');
  try {
    const { blob } = await apiFetchBlob(`/attendance/${attendanceId}/justification-attachment`);
    const url = URL.createObjectURL(blob);
    if (preview) {
      preview.location.href = url;
    } else {
      window.location.assign(url);
    }
  } catch {
    preview?.close();
    toast.error('No pudimos abrir el comprobante. Probá de nuevo.');
  }
}

function actionErrorMessage(action, error) {
  const detail = error?.message ? ` ${error.message}` : '';
  return `No pudimos ${action}.${detail} Revisá la lista y probá de nuevo.`;
}

function toRequestItem(s) {
  return {
    key: `correction-${s.id}`,
    kind: 'correction',
    ref: s.id,
    studentName: s.studentName,
    title: [s.subjectName, s.sectionName, s.code].filter(Boolean).join(' · '),
    classDate: s.classDate,
    requestedBy: s.requestedByName,
    ageSource: s.createdAt,
    change: `${ESTADO_LABEL[s.previousStatus] ?? s.previousStatus} → ${ESTADO_LABEL[s.requestedStatus] ?? s.requestedStatus}`,
    reason: s.reason,
    hasAttachment: false,
    reversal: s.revertedAt ? { byName: s.revertedByName, at: s.revertedAt, reason: s.revertReason } : null,
  };
}

function toJustificationItem(j) {
  return {
    key: `justification-${j.attendanceId}`,
    kind: 'justification',
    ref: j.attendanceId,
    studentName: j.studentName,
    title: [j.subjectName, j.sectionName, j.code].filter(Boolean).join(' · '),
    classDate: j.classDate,
    requestedBy: null,
    ageSource: j.classDate,
    change: 'Ausente → Justificada',
    reason: j.reason,
    hasAttachment: Boolean(j.attachmentUrl),
  };
}

function toResolvedItem(r) {
  const base = toRequestItem(r);
  const justification = r.requestedStatus === 'JUSTIFIED';
  return {
    ...base,
    key: `resolved-${r.id}`,
    kind: justification ? 'justification' : 'correction',
    resolution: {
      result: r.status,
      decidedByName: r.decidedByName,
      decidedAt: r.decidedAt,
      rejectionReason: r.rejectionReason,
      requestId: r.id,
      revertible: r.revertible === true,
      revertibleUntil: r.revertibleUntil,
      studentName: r.studentName,
      previousStatusLabel: ESTADO_LABEL[r.previousStatus] ?? r.previousStatus,
    },
  };
}

function toResolvedJustificationItem(j) {
  return {
    ...toJustificationItem(j),
    key: `resolved-justification-${j.attendanceId}`,
    resolution: {
      result: j.status,
      decidedByName: j.decidedByName,
      decidedAt: j.decidedAt,
      rejectionReason: j.rejectionReason,
      attendanceId: j.attendanceId,
      direct: true,
      recordedByStaff: j.recordedByStaff === true,
      revertible: j.revertible === true,
      revertibleUntil: j.revertibleUntil,
      studentName: j.studentName,
    },
  };
}

function newestContiguous(pages) {
  const decidedAt = (item) => String(item.resolution.decidedAt);
  const cutoff = pages
    .filter((page) => page.items.length > 0 && page.total > page.items.length)
    .map((page) => decidedAt(page.items[page.items.length - 1]))
    .sort()
    .pop();
  return pages
    .flatMap((page) => page.items)
    .filter((item) => !cutoff || decidedAt(item) >= cutoff)
    .sort((a, b) => decidedAt(b).localeCompare(decidedAt(a)));
}

function ReversalLine({ reversal, prefix }) {
  return (
    <div className="text-size-12-5 text-ink-soft" data-testid="reversal-line">
      {prefix} {reversal.byName ?? 'sistema'} · {formatDayKey(reversal.at)}
      {reversal.reason ? `: ${reversal.reason}` : ''}
    </div>
  );
}

function StudentCell({ item }) {
  return (
    <div className="min-w-0 whitespace-normal" data-testid={`attendance-request-${item.key}`}>
      <div className="font-semibold text-ink">{item.studentName}</div>
      <div className="text-size-12 text-ink-faint">{item.requestedBy ? `Docente: ${item.requestedBy}` : 'Alumno'}</div>
    </div>
  );
}

function SubjectCell({ item }) {
  return (
    <div className="min-w-0 whitespace-normal">
      <div className="text-ink">{item.title}</div>
      <div className="text-size-12 text-ink-faint">Clase del {formatDayKey(item.classDate)}</div>
    </div>
  );
}

function ChangeCell({ item }) {
  return (
    <div className="min-w-0 whitespace-normal">
      <div className="font-medium text-ink">{item.change}</div>
      <div className="flex flex-wrap items-center gap-x-1.5 text-size-12-5 text-ink-soft">
        <span>{item.reason}</span>
        {item.kind === 'justification' &&
          (item.hasAttachment ? (
            <Button
              variant="link"
              size="inline"
              type="button"
              onClick={() => openJustificationAttachment(item.ref)}
              className="text-size-12-5 font-bold text-primary"
            >
              <Paperclip className="size-3.5" aria-hidden="true" />
              Ver adjunto
            </Button>
          ) : (
            <span className="text-ink-faint">Sin adjunto</span>
          ))}
      </div>
      {item.reversal && !item.resolution && <ReversalLine reversal={item.reversal} prefix="Revertida por" />}
    </div>
  );
}

function AgeLine({ item }) {
  const age = requestAge(item.ageSource);
  if (!age) return null;
  return (
    <span className={cn('flex items-center gap-1 whitespace-nowrap text-size-12', age.delayed ? 'font-semibold text-warning' : 'text-ink-soft')}>
      {age.delayed && <TriangleAlert className="size-3.5" aria-hidden="true" />}
      {age.label}
    </span>
  );
}

function TypeCell({ item }) {
  return (
    <div className="flex flex-col items-start gap-1">
      <div className="flex flex-wrap items-center gap-1.5">
        <StatusPill tone={item.kind === 'justification' ? 'accent' : 'neutral'}>{KIND_LABEL[item.kind]}</StatusPill>
        {item.reversal && !item.resolution && <StatusPill tone="warning">Revertida</StatusPill>}
      </div>
      {!item.resolution && <AgeLine item={item} />}
    </div>
  );
}

function ResolutionCell({ item, onRevert }) {
  const { resolution } = item;
  const pill = RESULT_PILL[resolution.result];
  const deadline = formatDayKey(resolution.revertibleUntil);
  return (
    <div className="flex min-w-0 flex-col items-start gap-1.5 whitespace-normal" data-testid="resolution-footer">
      {pill && <StatusPill tone={pill.tone}>{pill.label}</StatusPill>}
      <span className="text-size-12-5 text-ink-soft">
        {pill?.verb}
        {resolution.decidedByName || !resolution.direct ? ` por ${resolution.decidedByName ?? 'sistema'}` : ''} ·{' '}
        {formatDayKey(resolution.decidedAt)}
      </span>
      {item.reversal && <ReversalLine reversal={item.reversal} prefix="Revertida antes por" />}
      {resolution.result === 'REJECTED' && resolution.rejectionReason && (
        <div className="text-size-12-5">
          <span className="text-ink-faint">Motivo del rechazo: </span>
          <span className="text-ink">{resolution.rejectionReason}</span>
        </div>
      )}
      {resolution.revertible ? (
        <div className="flex flex-wrap items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            className="min-h-11 sm:min-h-0"
            aria-label={`Revertir, hasta el fin del día ${deadline}`}
            onClick={() => onRevert(item)}
          >
            <Undo2 className="size-3.5" aria-hidden="true" />
            Revertir
          </Button>
          <span className="text-size-12-5 text-ink-faint">Revertible hasta el fin del día {deadline}</span>
        </div>
      ) : (
        <div className="text-size-12-5 text-ink-faint">Pasaron más de 7 días: ya no se puede revertir.</div>
      )}
    </div>
  );
}

function RowActions({ item, busy, onApprove, onReject }) {
  return (
    <div className="flex justify-end gap-2">
      <Button variant="outline" size="sm" className="min-h-11 sm:min-h-0" onClick={() => onReject(item)} disabled={busy}>Rechazar</Button>
      <Button variant="primary" size="sm" className="min-h-11 sm:min-h-0" onClick={() => onApprove(item)} disabled={busy}>Aprobar</Button>
    </div>
  );
}

const SHARED_COLUMNS = [
  {
    id: 'student',
    header: 'Alumno',
    accessorFn: (item) => item.studentName,
    meta: { cardTitle: true, rowHeader: true, filterable: true, filterTitle: 'Alumno' },
    cell: ({ row }) => <StudentCell item={row.original} />,
  },
  {
    id: 'subject',
    header: 'Materia y clase',
    accessorFn: (item) => item.title,
    meta: { cardBlock: true, filterable: true, filterTitle: 'Materia y clase' },
    cell: ({ row }) => <SubjectCell item={row.original} />,
  },
  {
    id: 'change',
    header: 'Cambio pedido',
    accessorFn: (item) => item.change,
    meta: { cardBlock: true, filterable: true, filterTitle: 'Cambio pedido' },
    cell: ({ row }) => <ChangeCell item={row.original} />,
  },
  {
    id: 'type',
    header: 'Tipo',
    accessorFn: (item) => KIND_LABEL[item.kind],
    meta: { filterable: true, filterTitle: 'Tipo' },
    cell: ({ row }) => <TypeCell item={row.original} />,
  },
];

function pendingColumns({ busy, onApprove, onReject }) {
  return [
    ...SHARED_COLUMNS,
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      meta: { cardAction: true },
      cell: ({ row }) => <RowActions item={row.original} busy={busy} onApprove={onApprove} onReject={onReject} />,
    },
  ];
}

function resolvedColumns({ onRevert }) {
  return [
    ...SHARED_COLUMNS,
    {
      id: 'result',
      header: 'Resultado',
      accessorFn: (item) => RESULT_PILL[item.resolution.result]?.label ?? item.resolution.result,
      meta: { filterable: true, filterTitle: 'Resultado', cardBlock: true },
      cell: ({ row }) => <ResolutionCell item={row.original} onRevert={onRevert} />,
    },
  ];
}

function matchesQuery(item, query) {
  if (!query) return true;
  const haystack = `${item.studentName} ${item.title}`.toLowerCase();
  return haystack.includes(query);
}

function MoreRows({ testId, shown, total, noun, fetching, onMore }) {
  if (total <= shown) return null;
  return (
    <div className="flex flex-col items-center gap-2 text-size-12-5 text-ink-soft" data-testid={testId}>
      <span>Mostrando {shown} de {total} {noun}</span>
      <Button variant="outline" size="sm" disabled={fetching} onClick={onMore}>
        Ver más
      </Button>
    </div>
  );
}

export function SolicitudesAsistencia() {
  const corrections = useSolicitudesPendientes();
  const [justificationSize, setJustificationSize] = useState(JUSTIFICATIONS_PAGE_SIZE);
  const justifications = useJustificacionesPendientes(justificationSize);
  const approveCorrection = useAprobarSolicitud();
  const rejectCorrection = useRechazarSolicitud();
  const approveJustification = useAprobarJustificacion();
  const rejectJustification = useRechazarJustificacion();
  const revertDecision = useRevertAttendanceDecision();
  const revertJustification = useRevertJustificationDecision();
  const isCompactViewport = useMediaQuery('(max-width: 767px)');
  const [searchParams] = useSearchParams();
  const tabParam = searchParams.get('tab');
  const [section, setSection] = useState(tabParam === 'resueltas' ? 'resolved' : 'pending');
  const [pendingFilters, setPendingFilters] = useState(() =>
    TYPE_FILTER_BY_PARAM[tabParam] ? [{ id: 'type', value: [TYPE_FILTER_BY_PARAM[tabParam]] }] : [],
  );
  const [resolvedFilters, setResolvedFilters] = useState([]);
  const [query, setQuery] = useState('');
  const [resolvedSize, setResolvedSize] = useState(RESOLVED_PAGE_SIZE);
  const [rejecting, setRejecting] = useState(null);
  const [reverting, setReverting] = useState(null);
  const resolved = useResolvedAttendanceRequests({ size: resolvedSize });
  const approvedJustifications = useResolvedJustifications({ status: 'APPROVED', size: resolvedSize });
  const rejectedJustifications = useResolvedJustifications({ status: 'REJECTED', size: resolvedSize });
  const resolvedJustifications = [approvedJustifications, rejectedJustifications];

  const correctionItems = (corrections.data ?? []).map(toRequestItem);
  const justificationItems = (justifications.data?.items ?? []).map(toJustificationItem);
  const justificationTotal = justifications.data?.totalElements ?? justificationItems.length;
  const pendingTotal = correctionItems.length + justificationTotal;
  const resolvedItems = newestContiguous([
    { items: (resolved.data?.items ?? []).map(toResolvedItem), total: resolved.data?.totalElements },
    ...resolvedJustifications.map((result) => ({
      items: (result.data?.items ?? []).map(toResolvedJustificationItem),
      total: result.data?.totalElements,
    })),
  ]);
  const resolvedTotal = [resolved, ...resolvedJustifications].reduce(
    (total, result) => total + (result.data?.totalElements ?? result.data?.items?.length ?? 0),
    0,
  );
  const showingResolved = section === 'resolved';
  const activeQueries = showingResolved ? [resolved, ...resolvedJustifications] : [corrections, justifications];
  const isLoading = activeQueries.some((result) => result.isLoading);
  const failed = activeQueries.find((result) => result.isError && result.data === undefined);
  const busy =
    approveCorrection.isPending || rejectCorrection.isPending || approveJustification.isPending || rejectJustification.isPending;
  const needle = query.trim().toLowerCase();
  const pendingItems = [...correctionItems, ...justificationItems].sort((a, b) => (requestAge(b.ageSource)?.days ?? 0) - (requestAge(a.ageSource)?.days ?? 0));
  const rows = (showingResolved ? resolvedItems : pendingItems).filter((item) => matchesQuery(item, needle));
  const counts = { pending: pendingTotal, resolved: resolvedTotal };

  async function approve(item) {
    try {
      if (item.kind === 'justification') await approveJustification.mutateAsync(item.ref);
      else await approveCorrection.mutateAsync(item.ref);
      toast.success(item.kind === 'justification' ? 'Justificación aprobada' : 'Solicitud aprobada');
    } catch (error) {
      toast.error(actionErrorMessage(item.kind === 'justification' ? 'aprobar la justificación' : 'aprobar la solicitud', error));
    }
  }

  async function confirmReject(reason) {
    try {
      if (rejecting.kind === 'justification') await rejectJustification.mutateAsync({ attendanceId: rejecting.ref, reason });
      else await rejectCorrection.mutateAsync({ id: rejecting.ref, reason });
      toast.success(rejecting.kind === 'justification' ? 'Justificación rechazada' : 'Solicitud rechazada');
      setRejecting(null);
      return true;
    } catch (error) {
      toast.error(actionErrorMessage(rejecting.kind === 'justification' ? 'rechazar la justificación' : 'rechazar la solicitud', error));
      return false;
    }
  }

  async function confirmRevert(reason) {
    try {
      if (reverting.resolution.direct) {
        await revertJustification.mutateAsync({ attendanceId: reverting.resolution.attendanceId, reason });
      } else {
        await revertDecision.mutateAsync({ id: reverting.resolution.requestId, reason });
      }
      toast.success(
        reverting.resolution.recordedByStaff
          ? 'Decisión revertida. La inasistencia volvió a Ausente.'
          : 'Decisión revertida. La solicitud volvió a Pendientes.',
      );
    } catch (error) {
      toast.error(describeError(error).message);
    }
    setReverting(null);
    return true;
  }

  const rejectingJustification = rejecting?.kind === 'justification';
  const revertCopy = reverting
    ? revertDialogCopy({
        kind: reverting.kind,
        result: reverting.resolution.result,
        studentName: reverting.resolution.studentName,
        previousStatusLabel: reverting.resolution.previousStatusLabel,
        direct: reverting.resolution.direct,
        recordedByStaff: reverting.resolution.recordedByStaff,
      })
    : null;
  const columns = showingResolved
    ? resolvedColumns({ onRevert: setReverting })
    : pendingColumns({ busy, onApprove: approve, onReject: setRejecting });
  const emptyState = needle ? (
    <EmptyState variant="filtered" title="No hay solicitudes para mostrar" description="Probá con otra búsqueda." className="py-8" />
  ) : showingResolved ? (
    <EmptyState title={RESOLVED_EMPTY.title} description={RESOLVED_EMPTY.description} className="py-8" />
  ) : (
    <EmptyState title="Sin solicitudes pendientes" description="Cuando haya una corrección o una justificación, aparece acá." className="py-8" />
  );

  return (
    <PageContainer
      title="Solicitudes de asistencia"
      description="Correcciones pedidas por docentes y justificaciones de inasistencia"
    >
      <div className="flex flex-col gap-3">
        <KpiSegmentedGroup label="Estado de las solicitudes">
          {SECTIONS.map((item) => (
            <KpiFilterChip
              key={item.value}
              variant="segmented"
              label={item.label}
              count={counts[item.value]}
              pressed={section === item.value}
              onClick={() => setSection(item.value)}
            />
          ))}
        </KpiSegmentedGroup>
        <Buscador
          ariaLabel="Buscar por alumno o materia"
          placeholder="Buscar por alumno o materia"
          value={query}
          onChange={setQuery}
        />
        <DataTable
          key={section}
          columns={columns}
          data={rows}
          getRowId={(item) => item.key}
          isLoading={isLoading}
          isError={Boolean(failed)}
          onRetry={() => failed?.refetch()}
          errorMessage="No pudimos cargar las solicitudes"
          caption={showingResolved ? 'Solicitudes resueltas' : 'Solicitudes pendientes'}
          minWidth={980}
          pageSize={isCompactViewport ? TALL_ROW_PAGE_SIZE : STANDARD_PAGE_SIZE}
          columnFilters={showingResolved ? resolvedFilters : pendingFilters}
          onColumnFiltersChange={showingResolved ? setResolvedFilters : setPendingFilters}
                    emptyState={emptyState}
        />
        {!isLoading && !showingResolved && (
          <MoreRows
            testId="justifications-pagination"
            shown={justificationItems.length}
            total={justificationTotal}
            noun="justificaciones"
            fetching={justifications.isFetching}
            onMore={() => setJustificationSize((size) => size + JUSTIFICATIONS_PAGE_SIZE)}
          />
        )}
        {!isLoading && showingResolved && (
          <MoreRows
            testId="resolved-pagination"
            shown={resolvedItems.length}
            total={resolvedTotal}
            noun="solicitudes"
            fetching={resolved.isFetching || resolvedJustifications.some((result) => result.isFetching)}
            onMore={() => setResolvedSize((size) => size + RESOLVED_PAGE_SIZE)}
          />
        )}
      </div>

      <ModalMotivo
        open={rejecting !== null}
        onClose={() => setRejecting(null)}
        confirmando={rejectCorrection.isPending || rejectJustification.isPending}
        requerido
        minLength={MIN_REJECTION_REASON_LENGTH}
        showCounter
        titulo={rejectingJustification ? 'Rechazar justificación' : 'Rechazar solicitud'}
        descripcion={
          rejectingJustification
            ? 'El alumno recibe este motivo y la inasistencia sigue como Ausente.'
            : 'El docente recibe este motivo y la asistencia queda como estaba.'
        }
        placeholder="Explicá por qué se rechaza"
        confirmarVariant="destructive"
        onConfirmar={confirmReject}
      />

      <ModalMotivo
        open={reverting !== null}
        onClose={() => setReverting(null)}
        confirmando={revertDecision.isPending || revertJustification.isPending}
        requerido
        minLength={MIN_REJECTION_REASON_LENGTH}
        showCounter
        titulo={revertCopy?.title ?? 'Revertir decisión'}
        descripcion={revertCopy?.description}
        placeholder={revertCopy?.placeholder}
        confirmarLabel="Revertir"
        confirmarVariant="primary"
        mensajeRequerido="El motivo de la reversión es obligatorio."
        onConfirmar={confirmRevert}
      />
    </PageContainer>
  );
}
