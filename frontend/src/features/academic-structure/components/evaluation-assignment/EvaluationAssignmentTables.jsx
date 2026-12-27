import { DataTable } from '@/components/table/DataTable';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import {
  blockReasonOf,
  changeTextOf,
  gradesSummaryOf,
} from '@/features/academic-structure/lib/subjectEvaluationAssignment';

function SubjectNameCell({ item }) {
  return (
    <div className="min-w-0">
      <b className="block truncate font-medium text-ink">{item.subjectName}</b>
      <span className="text-size-12 text-ink-faint">{item.subjectCode}</span>
    </div>
  );
}

function buildAssignableColumns({ schemeById, nextScheme }) {
  return [
    {
      id: 'subject',
      header: 'Materia',
      accessorKey: 'subjectName',
      meta: { cardTitle: true },
      cell: ({ row }) => <SubjectNameCell item={row.original} />,
    },
    {
      id: 'current',
      header: 'Evaluación hoy',
      accessorFn: (item) => schemeById[item.previousEvaluationSchemeId]?.name ?? 'Sin evaluación',
      cell: ({ row }) => {
        const previousScheme = schemeById[row.original.previousEvaluationSchemeId];
        return previousScheme ? (
          <span className="text-ink-soft">{previousScheme.name}</span>
        ) : (
          <StatusPill tone="warning">Sin evaluación</StatusPill>
        );
      },
    },
    {
      id: 'change',
      header: 'Cambio',
      accessorFn: (item) => changeTextOf(item, { previousScheme: schemeById[item.previousEvaluationSchemeId], nextScheme }),
      cell: ({ row }) => (
        <span className="font-bold tabular-nums text-ink">
          {changeTextOf(row.original, { previousScheme: schemeById[row.original.previousEvaluationSchemeId], nextScheme })}
        </span>
      ),
    },
    {
      id: 'grades',
      header: 'Notas cargadas',
      accessorFn: (item) => gradesSummaryOf(item),
      cell: ({ row }) =>
        row.original.hasLoadedGrades ? (
          <span className="flex flex-wrap items-center gap-2">
            <StatusPill tone="success">Compatibles</StatusPill>
            <span className="text-size-12 text-ink-soft tabular-nums">{gradesSummaryOf(row.original)}</span>
          </span>
        ) : (
          <span className="text-ink-faint">—</span>
        ),
    },
  ];
}

function buildBlockedColumns({ nextScheme }) {
  return [
    {
      id: 'subject',
      header: 'Materia',
      accessorKey: 'subjectName',
      meta: { cardTitle: true },
      cell: ({ row }) => <SubjectNameCell item={row.original} />,
    },
    {
      id: 'reason',
      header: 'Motivo',
      accessorFn: (item) => blockReasonOf(item, nextScheme).label,
      cell: ({ row }) => {
        const reason = blockReasonOf(row.original, nextScheme);
        return (
          <span className="flex flex-col items-start gap-1">
            <StatusPill tone={reason.tone}>{reason.label}</StatusPill>
            <span className="text-size-12 text-ink-soft">{reason.text}</span>
          </span>
        );
      },
    },
  ];
}

export function AssignableSubjectsTable({ items, schemeById, nextScheme }) {
  return (
    <DataTable
      columns={buildAssignableColumns({ schemeById, nextScheme })}
      data={items}
      getRowId={(item) => String(item.subjectId)}
      minWidth={640}
      caption="Materias que se modifican"
      emptyState={<EmptyState title="No hay materias para modificar" />}
    />
  );
}

export function BlockedSubjectsTable({ items, nextScheme, caption }) {
  return (
    <DataTable
      columns={buildBlockedColumns({ nextScheme })}
      data={items}
      getRowId={(item) => String(item.subjectId)}
      minWidth={640}
      caption={caption}
      emptyState={<EmptyState title="No hay materias en esta lista" />}
    />
  );
}
