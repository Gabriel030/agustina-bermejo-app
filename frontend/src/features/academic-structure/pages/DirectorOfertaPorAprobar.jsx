import { Link, useNavigate } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { EmbeddablePage } from '@/components/EmbeddablePage';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { TrayRowDecision } from '@/components/director/TrayRowDecision';
import { formatearFecha } from '@/lib/comisiones';
import { ageLabel } from '@/lib/aprobaciones';
import { useTrayDecision } from '@/hooks/useTrayDecision';
import { useApproveOfferCycle, usePendingOfferCycles, useRejectOfferCycle } from '@/features/academic-structure/hooks/useOfferApproval';
import { OFFER_APPROVALS_PATH, cycleTargetKind, cycleTargetName } from '@/features/academic-structure/lib/offerApproval';

const OFFER_DECISION_COPY = {
  approveTitle: 'Aprobar ciclo de oferta',
  rejectTitle: 'Rechazar ciclo',
  rejectDescription: 'Preceptoría recibe este motivo para corregir y volver a enviar el ciclo.',
  rejectPlaceholder: 'Qué hay que corregir',
};

function buildColumns(renderDecision) {
  return [
    {
      id: 'target',
      header: 'Carrera / curso',
      accessorFn: cycleTargetName,
      meta: { filterable: true, filterTitle: 'Carrera / curso', cardTitle: true },
      cell: ({ row }) => (
        <div className="flex flex-col">
          <Link
            to={`${OFFER_APPROVALS_PATH}/${row.original.id}`}
            className="inline-flex items-center gap-1 font-heading text-size-14 font-semibold text-ink hover:text-primary"
          >
            {cycleTargetName(row.original)}
            <ChevronRight aria-hidden="true" className="size-4 text-ink-faint" />
          </Link>
          <span className="text-size-12 text-ink-faint">{cycleTargetKind(row.original)}</span>
        </div>
      ),
    },
    {
      id: 'term',
      header: 'Período',
      accessorFn: (cycle) => cycle.termName,
      meta: { filterable: true, filterTitle: 'Período' },
      cell: ({ row }) => <span className="text-ink">{row.original.termName}</span>,
    },
    {
      id: 'sectionCount',
      header: 'Comisiones',
      accessorFn: (cycle) => cycle.sectionCount,
      meta: { align: 'right' },
      cell: ({ row }) => <span className="tabular-nums text-ink">{row.original.sectionCount}</span>,
    },
    {
      id: 'submittedBy',
      header: 'Enviado por',
      accessorFn: (cycle) => cycle.submittedByName ?? '',
      enableSorting: false,
      cell: ({ row }) => <span className="text-ink">{row.original.submittedByName ?? '—'}</span>,
    },
    {
      id: 'submittedAt',
      header: 'Enviado',
      accessorFn: (cycle) => cycle.submittedAt ?? '',
      cell: ({ row }) => (
        <div className="flex flex-col">
          <span className="tabular-nums text-ink">{formatearFecha(row.original.submittedAt) ?? '—'}</span>
          <span className="text-size-12 text-ink-faint">{ageLabel(row.original.submittedAt)}</span>
        </div>
      ),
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

function cycleSummary(cycle) {
  return (
    <>
      <div className="font-semibold">{cycleTargetName(cycle)}</div>
      <div>
        {cycle.termName} · {cycle.sectionCount} comisiones
      </div>
    </>
  );
}

export function DirectorOfertaPorAprobar({ embedded = false }) {
  const navigate = useNavigate();
  const { data, isLoading, isError, refetch } = usePendingOfferCycles();
  const approveCycle = useApproveOfferCycle();
  const rejectCycle = useRejectOfferCycle();
  const decision = useTrayDecision({
    approve: (cycle) => approveCycle.mutateAsync({ cycleId: cycle.id }),
    reject: (cycle, reason) => rejectCycle.mutateAsync({ cycleId: cycle.id, reason }),
    approvedMessage: 'Ciclo aprobado',
    rejectedMessage: 'Ciclo rechazado',
  });
  const confirming = approveCycle.isPending || rejectCycle.isPending;

  function renderDecision(cycle) {
    return (
      <TrayRowDecision
        itemName={cycleTargetName(cycle)}
        summary={cycleSummary(cycle)}
        copy={OFFER_DECISION_COPY}
        confirming={confirming}
        onApprove={() => decision.approve(cycle)}
        onReject={(reason) => decision.reject(cycle, reason)}
      />
    );
  }

  return (
    <EmbeddablePage embedded={embedded}
      title="Oferta por aprobar"
      description="Ciclos de oferta académica enviados por Preceptoría."
      back={{ to: '/director/aprobaciones', label: 'Volver a Aprobaciones' }}
    >
      <Card className="p-2">
        <DataTable
          columns={buildColumns(renderDecision)}
          data={data}
          getRowId={(cycle) => String(cycle.id)}
          isLoading={isLoading}
          isError={isError}
          onRetry={refetch}
          errorMessage="No pudimos cargar la oferta por aprobar."
          onRowClick={(cycle) => navigate(`${OFFER_APPROVALS_PATH}/${cycle.id}`)}
          initialSorting={[{ id: 'submittedAt', desc: false }]}
          minWidth={880}
          emptyState={
            <EmptyState
              title="No hay ciclos esperando tu decisión"
              description="Cuando Preceptoría envíe un ciclo de oferta, va a aparecer acá."
            />
          }
        />
      </Card>
    </EmbeddablePage>
  );
}
