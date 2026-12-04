import { useMemo } from 'react';
import { Button } from '@/components/ui/button';
import { GlassCard } from '@/components/GlassCard';
import { DataTable } from '@/components/table/DataTable';
import { SessionCard } from '@/features/informative-sessions/components/SessionCard';
import { SessionModality } from '@/features/informative-sessions/components/SessionModality';
import { SessionSeats } from '@/features/informative-sessions/components/SessionSeats';
import { describeSchedule, toInstant } from '@/features/informative-sessions/lib/sessionSchedule';
import { useMediaQuery } from '@/hooks/useMediaQuery';

function buildColumns({ programNames, showFullPill, onOpen }) {
  return [
    {
      id: 'when',
      header: 'Fecha y hora',
      accessorFn: (session) => toInstant(session.scheduledAt).getTime(),
      meta: { headerClassName: 'w-[16%]' },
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
      id: 'title',
      header: 'Reunión',
      enableSorting: false,
      meta: { headerClassName: 'w-[36%]' },
      cell: ({ row }) => {
        const session = row.original;
        const programName = programNames.get(session.relatedProgramId);
        return (
          <div className="min-w-0">
            <Button
              type="button"
              variant="ghost"
              size="inline"
              className="max-w-full justify-start text-left font-semibold text-ink hover:bg-transparent"
              onClick={() => onOpen(session)}
            >
              {session.title}
            </Button>
            {programName && <div className="truncate text-size-13 text-ink-soft">{programName}</div>}
          </div>
        );
      },
    },
    {
      id: 'modality',
      header: 'Modalidad',
      enableSorting: false,
      meta: { headerClassName: 'w-[22%]' },
      cell: ({ row }) => <SessionModality session={row.original} />,
    },
    {
      id: 'registrations',
      header: 'Inscriptos',
      enableSorting: false,
      meta: { headerClassName: 'w-[26%]' },
      cell: ({ row }) => <SessionSeats session={row.original} showFullPill={showFullPill} />,
    },
  ];
}

export function SessionsList({ sessions, programNames, caption, showFullPill = false, descending = false, onOpen }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const columns = useMemo(() => buildColumns({ programNames, showFullPill, onOpen }), [programNames, showFullPill, onOpen]);

  if (compact) {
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
    <GlassCard className="overflow-hidden">
      <DataTable
        columns={columns}
        data={sessions}
        getRowId={(session) => String(session.id)}
        initialSorting={[{ id: 'when', desc: descending }]}
        minWidth={720}
        onRowClick={onOpen}
        className="table-fixed"
        caption={caption}
      />
    </GlassCard>
  );
}
