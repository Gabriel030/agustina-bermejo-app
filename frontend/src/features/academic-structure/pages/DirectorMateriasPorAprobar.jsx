import { useMemo } from 'react';
import { EmbeddablePage } from '@/components/EmbeddablePage';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { TrayRowDecision } from '@/components/director/TrayRowDecision';
import { useTrayDecision } from '@/hooks/useTrayDecision';
import { useSubjects, useApproveSubject, useRejectSubject } from '@/features/academic-structure/hooks/useSubjects';
import { buildSubjectBankRows } from '@/features/academic-structure/lib/subjectBank';
import { useNavigate } from 'react-router-dom';

const SUBJECT_DECISION_COPY = {
  approveTitle: 'Aprobar materia',
  rejectTitle: 'Rechazar materia',
  rejectDescription: 'Administración recibe este motivo para corregir y volver a enviar la materia.',
  rejectPlaceholder: 'Qué hay que corregir',
};

function buildColumns(renderDecision) {
  return [
    {
      id: 'name',
      header: 'Materia',
      accessorFn: (subject) => subject.name,
      meta: { filterable: true, filterTitle: 'Materia', cardTitle: true },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col">
          <span className="truncate font-heading text-size-14 font-semibold text-ink">{row.original.name}</span>
          <span className="text-size-12 text-ink-faint">{row.original.code}</span>
        </div>
      ),
    },
    {
      id: 'program',
      header: 'Carrera',
      accessorFn: (subject) => subject.programLabel,
      meta: { filterable: true, filterTitle: 'Carrera' },
      cell: ({ row }) => <span className="min-w-40 max-w-72 whitespace-normal text-ink-soft">{row.original.programLabel}</span>,
    },
    {
      id: 'hours',
      header: 'Carga horaria',
      accessorFn: (subject) => subject.hours,
      meta: { align: 'right' },
      cell: ({ row }) => <span className="tabular-nums text-ink">{row.original.hours} h</span>,
    },
    {
      id: 'decision',
      header: '',
      enableSorting: false,
      meta: { cardAction: true },
      cell: ({ row }) => renderDecision(row.original),
    },
  ];
}

export function DirectorMateriasPorAprobar({ embedded = false }) {
  const navigate = useNavigate();
  const pendingSubjects = useSubjects('PENDING_APPROVAL');
  const approveSubject = useApproveSubject();
  const rejectSubject = useRejectSubject();
  const rows = useMemo(() => buildSubjectBankRows({ subjects: pendingSubjects.data }), [pendingSubjects.data]);
  const decision = useTrayDecision({
    approve: (subject) => approveSubject.mutateAsync(subject.id),
    reject: (subject, reason) => rejectSubject.mutateAsync({ id: subject.id, reason }),
    approvedMessage: 'Materia aprobada',
    rejectedMessage: 'Materia rechazada',
  });
  const confirming = approveSubject.isPending || rejectSubject.isPending;

  function renderDecision(subject) {
    return (
      <TrayRowDecision
        itemName={subject.name}
        summary={
          <>
            <div className="font-semibold">{subject.name}</div>
            <div>{subject.programLabel}</div>
          </>
        }
        copy={SUBJECT_DECISION_COPY}
        confirming={confirming}
        onApprove={() => decision.approve(subject)}
        onReject={(reason) => decision.reject(subject, reason)}
      />
    );
  }

  return (
    <EmbeddablePage embedded={embedded} title="Materias por aprobar" description="Materias enviadas por Administración al banco.">
      <Card className="p-2">
        <DataTable
          columns={buildColumns(renderDecision)}
          data={rows}
          onRowClick={(subject) => navigate(`/director/gestion-academica/${subject.id}/programa`)}
          getRowId={(subject) => String(subject.id)}
          isLoading={pendingSubjects.isLoading}
          isError={pendingSubjects.isError}
          onRetry={pendingSubjects.refetch}
          errorMessage="No pudimos cargar las materias por aprobar."
          initialSorting={[{ id: 'name', desc: false }]}
          minWidth={720}
          emptyState={
            <EmptyState
              title="No hay materias esperando tu decisión"
              description="Cuando Administración envíe una materia al banco, va a aparecer acá."
            />
          }
        />
      </Card>
    </EmbeddablePage>
  );
}
