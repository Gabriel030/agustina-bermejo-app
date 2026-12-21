import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { LoadErrorState } from '@/components/LoadErrorState';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { AbsenceTypeSelect } from '@/features/attendance/components/AbsenceTypeSelect';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { JustificarFaltaDialog } from '@/features/attendance/components/JustificarFaltaDialog';
import { useEnrollmentAttendance } from '@/features/attendance/hooks/useStaffAbsences';
import {
  countComputedAbsences,
  describeAbsenceStatus,
  describeDeadline,
  formatIsoDate,
  listAbsences,
} from '@/features/attendance/lib/absenceRows';

function DeadlineCell({ entry }) {
  if (entry.status === 'JUSTIFIED') return <span className="text-ink-faint">Resuelta el {formatIsoDate(entry.justifiedAt)}</span>;
  const deadline = describeDeadline(entry);
  if (!deadline) return <span className="text-ink-faint">—</span>;
  return (
    <span className="flex flex-wrap items-center gap-x-2 gap-y-1">
      <StatusPill tone={deadline.open ? 'success' : 'danger'}>{deadline.label}</StatusPill>
      <span className="text-ink-faint">{deadline.detail}</span>
    </span>
  );
}

function StatusCell({ entry }) {
  const status = describeAbsenceStatus(entry);
  return (
    <div className="flex flex-col gap-1">
      <StatusPill tone={status.tone}>{status.label}</StatusPill>
      {entry.status === 'ABSENT' && entry.justificationRejectionReason && (
        <span className="text-size-12 text-ink-faint">Motivo del rechazo: {entry.justificationRejectionReason}</span>
      )}
    </div>
  );
}

function ActionCell({ entry, canJustify, solicitudesPath, onJustify, studentName }) {
  if (!canJustify) return <span className="text-size-12 text-ink-faint">Solo lectura</span>;
  if (entry.status === 'JUSTIFIED') return <span className="text-size-12 text-ink-faint">Sin acción</span>;
  if (entry.status === 'JUSTIFICATION_PENDING') {
    return (
      <Button asChild variant="outline">
        <Link to={solicitudesPath}>Revisar solicitud</Link>
      </Button>
    );
  }
  return (
    <Button
      variant="outline"
      aria-label={`Justificar la inasistencia del ${formatIsoDate(entry.classDate)} de ${studentName}`}
      onClick={() => onJustify(entry)}
    >
      Justificar
    </Button>
  );
}

export function FaltasDeMateria({ sectionEnrollmentId, studentName, subjectLabel, canJustify, authorName, roleBase }) {
  const attendance = useEnrollmentAttendance(sectionEnrollmentId);
  const { permissionCodes } = useMyPermissions();
  const canAssignType = permissionCodes?.has('attendance.assign_absence_type') ?? false;
  const [selected, setSelected] = useState(null);
  const solicitudesPath = `/${roleBase}/solicitudes-de-asistencia?tab=justificaciones`;

  if (attendance.isLoading) {
    return (
      <div className="flex flex-col gap-2 p-3" aria-busy="true" aria-label="Cargando inasistencias">
        <Skeleton className="h-10 w-full" />
        <Skeleton className="h-10 w-full" />
      </div>
    );
  }
  if (attendance.isError) {
    return <LoadErrorState bare error={attendance.error} onRetry={() => attendance.refetch()} resource="las inasistencias" />;
  }

  const absences = listAbsences(attendance.data);
  const columns = [
    {
      id: 'classDate',
      header: 'Clase',
      accessorFn: (entry) => entry.classDate,
      enableSorting: false,
      meta: { cardTitle: true },
      cell: ({ row }) => <span className="font-semibold">{formatIsoDate(row.original.classDate)}</span>,
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (entry) => entry.status,
      enableSorting: false,
      cell: ({ row }) => <StatusCell entry={row.original} />,
    },
    {
      id: 'deadline',
      header: 'Plazo',
      accessorFn: (entry) => entry.justificationDeadline,
      enableSorting: false,
      cell: ({ row }) => <DeadlineCell entry={row.original} />,
    },
    ...(canAssignType
      ? [
          {
            id: 'absenceType',
            header: 'Tipo',
            accessorFn: (entry) => entry.absenceTypeName ?? '',
            enableSorting: false,
            cell: ({ row }) =>
              row.original.status === 'JUSTIFIED' ? (
                <span className="text-ink-faint">—</span>
              ) : (
                <AbsenceTypeSelect sectionEnrollmentId={sectionEnrollmentId} entry={row.original} studentName={studentName} />
              ),
          },
        ]
      : []),
    {
      id: 'action',
      header: '',
      enableSorting: false,
      cell: ({ row }) => (
        <ActionCell
          entry={row.original}
          canJustify={canJustify}
          solicitudesPath={solicitudesPath}
          studentName={studentName}
          onJustify={setSelected}
        />
      ),
    },
  ];

  return (
    <div className="flex flex-col gap-2 p-3">
      <h3 className="font-heading text-size-13 font-semibold text-ink">Inasistencias</h3>
      <DataTable
        columns={columns}
        data={absences}
        getRowId={(entry) => String(entry.id)}
        minWidth={canAssignType ? 760 : 560}
        emptyState={<EmptyState title="Sin inasistencias registradas." className="py-4" />}
      />
      {selected && (
        <JustificarFaltaDialog
          sectionEnrollmentId={sectionEnrollmentId}
          absence={selected}
          studentName={studentName}
          subjectLabel={subjectLabel}
          computedAbsences={countComputedAbsences(attendance.data)}
          authorName={authorName}
          onClose={() => setSelected(null)}
        />
      )}
    </div>
  );
}
