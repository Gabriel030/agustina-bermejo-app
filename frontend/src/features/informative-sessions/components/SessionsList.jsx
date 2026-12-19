import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { SessionCard } from '@/features/informative-sessions/components/SessionCard';
import { describeSchedule, toDateField, toInstant } from '@/features/informative-sessions/lib/sessionSchedule';
import { isSessionFull } from '@/features/enrollment';
import { useRegistrantsPath } from '@/features/informative-sessions/hooks/useRegistrantsPath';
import { useMediaQuery } from '@/hooks/useMediaQuery';

const NO_PROGRAM = '—';
const MODALITY_PILL = { ONLINE: 'Virtual', IN_PERSON: 'Presencial' };

function programOf(session, programNames) {
  return programNames.get(session.relatedProgramId) ?? NO_PROGRAM;
}

function SeatsCell({ session, showFullPill }) {
  const registrantsPath = useRegistrantsPath();
  const limited = session.capacity != null;
  return (
    <div className="flex items-center justify-end gap-2 tabular-nums">
      {showFullPill && isSessionFull(session) && <StatusPill tone="warning">Completa</StatusPill>}
      <Link
        to={registrantsPath(session.id)}
        aria-label={`Ver inscriptos de ${session.title}`}
        className="flex items-center gap-2 rounded-control font-semibold text-ink underline-offset-4 hover:underline max-md:min-h-11"
        onClick={(event) => event.stopPropagation()}
      >
        {session.registrationCount}
        <span className="text-size-13 font-normal text-ink-soft">{limited ? `de ${session.capacity}` : 'sin tope'}</span>
      </Link>
    </div>
  );
}

function buildColumns({ programNames, showFullPill, onOpen, onCancel }) {
  return [
    {
      id: 'title',
      header: 'Reunión',
      accessorFn: (session) => session.title,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'reunión', headerClassName: 'min-w-[220px]' },
      cell: ({ row }) => (
        <Button
          type="button"
          variant="ghost"
          size="inline"
          className="max-w-full justify-start text-left font-semibold text-ink hover:bg-transparent"
          onClick={() => onOpen(row.original)}
        >
          {row.original.title}
        </Button>
      ),
    },
    {
      id: 'program',
      header: 'Carrera',
      accessorFn: (session) => programOf(session, programNames),
      meta: { filterable: true, filterTitle: 'carrera' },
      cell: ({ row }) => <span className="whitespace-normal text-size-13 text-ink-soft">{programOf(row.original, programNames)}</span>,
    },
    {
      id: 'when',
      header: 'Fecha y hora',
      accessorFn: (session) => toDateField(session.scheduledAt),
      sortingFn: (a, b) => toInstant(a.original.scheduledAt) - toInstant(b.original.scheduledAt),
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
      cell: ({ row }) => {
        const schedule = describeSchedule(row.original);
        return (
          <div>
            <b className="block font-bold text-ink">{schedule.weekdayLabel}</b>
            <span className="text-size-13 tabular-nums text-ink-soft">{schedule.time}</span>
          </div>
        );
      },
    },
    {
      id: 'modality',
      header: 'Modalidad',
      accessorFn: (session) => MODALITY_PILL[session.modality] ?? session.modality,
      meta: { filterable: true, filterTitle: 'modalidad' },
      cell: ({ row }) => <StatusPill tone="neutral" icon={null}>{MODALITY_PILL[row.original.modality] ?? row.original.modality}</StatusPill>,
    },
    {
      id: 'registrations',
      header: 'Inscriptos',
      accessorFn: (session) => session.registrationCount,
      meta: { align: 'right', filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'inscriptos' },
      cell: ({ row }) => <SeatsCell session={row.original} showFullPill={showFullPill} />,
    },
    ...(onCancel
      ? [
          {
            id: 'actions',
            header: '',
            enableSorting: false,
            meta: { cardAction: true },
            cell: ({ row }) => (
              <Button
                type="button"
                variant="ghost"
                size="inline"
                className="text-danger hover:bg-danger/10 hover:text-danger"
                aria-label={`Cancelar reunión ${row.original.title}`}
                onClick={() => onCancel(row.original)}
              >
                Cancelar reunión
              </Button>
            ),
          },
        ]
      : []),
  ];
}

export function SessionsList({ sessions, programNames, caption, showFullPill = false, descending = false, onOpen, onCancel, emptyState }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const columns = useMemo(
    () => buildColumns({ programNames, showFullPill, onOpen, onCancel }),
    [programNames, showFullPill, onOpen, onCancel],
  );

  if (compact && sessions.length > 0) {
    return (
      <ul className="flex flex-col gap-3" aria-label="Reuniones informativas">
        {sessions.map((session) => (
          <li key={session.id}>
            <SessionCard
              session={session}
              programName={programNames.get(session.relatedProgramId)}
              showFullPill={showFullPill}
              onOpen={onOpen}
            />
          </li>
        ))}
      </ul>
    );
  }
  return (
    <DataTable
      columns={columns}
      data={sessions}
      getRowId={(session) => String(session.id)}
      initialSorting={[{ id: 'when', desc: descending }]}
      minWidth={820}
      onRowClick={onOpen}
      caption={caption}
      emptyState={emptyState}
      filteredEmptyState={emptyState}
    />
  );
}
