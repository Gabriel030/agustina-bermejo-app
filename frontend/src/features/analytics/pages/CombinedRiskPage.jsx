import { useMemo } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { CircleCheck, Lock, TriangleAlert } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Notice } from '@/components/Notice';
import { InfoTip } from '@/components/charts/InfoTip';
import { DataTable } from '@/components/table/DataTable';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { usePrograms, useRoleBasePath } from '@/features/academic-structure';
import { useCombinedRisk } from '@/features/analytics/hooks/useCombinedRisk';
import {
  COMBINED_RISK_PAGE_SIZE,
  combinedRiskSignalLabel,
  combinedRiskStudentLabel,
  readCombinedRiskPage,
  writeCombinedRiskPage,
} from '@/features/analytics/lib/combinedRisk';

const PAGE_TITLE = 'Riesgo combinado';
const PAGE_DESCRIPTION = 'Alumnos con dos o más señales de riesgo al mismo tiempo.';

const PAGE_HELP = (
  <InfoTip label="Qué es esta pantalla">
    Un alumno aparece cuando suma dos o más señales: inasistencias cerca del límite, dos o más materias desaprobadas en el período, sin actividad en los últimos 30 días o cuotas vencidas. Las cuotas vencidas solo cuentan si el cobro está activado. Se calcula al consultar, no se guarda.
  </InfoTip>
);

function buildColumns(basePath) {
  return [
    {
      id: 'student',
      header: 'Alumno',
      accessorFn: combinedRiskStudentLabel,
      meta: { rowHeader: true, cardTitle: true, headerClassName: 'w-[28%]' },
      cell: ({ row }) => {
        const item = row.original;
        return (
          <div className="flex min-w-0 flex-col whitespace-normal">
            <Link to={`${basePath}/alumnos/${item.studentId}`} aria-label={`Ver detalle de ${combinedRiskStudentLabel(item)}`} className="font-bold text-ink hover:underline">
              {combinedRiskStudentLabel(item)}
            </Link>
            <span className="text-size-12 tabular-nums text-ink-faint">DNI {item.documentNumber}</span>
          </div>
        );
      },
    },
    {
      id: 'program',
      header: 'Carrera',
      accessorFn: (item) => String(item.programId),
      meta: { cardBlock: true, filterable: true, filterSingle: true, filterTitle: 'carrera', keepOrder: true, headerClassName: 'w-[26%]' },
      cell: ({ row }) => <span className="whitespace-normal text-ink-soft">{row.original.programName}</span>,
    },
    {
      id: 'signals',
      header: 'Señales',
      accessorFn: (item) => item.signals.length,
      enableSorting: false,
      meta: { cardBlock: true, headerClassName: 'w-[46%]' },
      cell: ({ row }) => (
        <div className="flex flex-wrap gap-1.5 whitespace-normal">
          {row.original.signals.map((signal) => (
            <Badge key={signal} variant="warning">
              {combinedRiskSignalLabel(signal)}
            </Badge>
          ))}
        </div>
      ),
    },
  ];
}

function Forbidden() {
  return (
    <Card className="flex flex-1 flex-col p-12" role="alert">
      <EmptyState icon={<Lock className="size-8 text-ink-faint" aria-hidden="true" />} title="No tenés permiso para ver esta pantalla" />
    </Card>
  );
}

function LoadError({ onRetry }) {
  return (
    <Card className="flex flex-1 flex-col p-12" role="alert">
      <EmptyState
        icon={<TriangleAlert className="size-8 text-danger-ink" aria-hidden="true" />}
        title="No pudimos cargar el listado"
        description="Revisá tu conexión y volvé a intentarlo."
        action={
          <Button variant="outline" onClick={onRetry}>
            Reintentar
          </Button>
        }
      />
    </Card>
  );
}

export function CombinedRiskPage() {
  const basePath = useRoleBasePath();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const filters = readCombinedRiskPage(searchParams);
  const risk = useCombinedRisk(filters);
  const { data: programs = [] } = usePrograms();
  const columns = useMemo(() => buildColumns(basePath), [basePath]);
  const facets = useMemo(() => ({ program: programs.map((program) => ({ value: String(program.id), label: program.name })) }), [programs]);

  const update = (changes) => setSearchParams(writeCombinedRiskPage({ ...filters, ...changes }), { replace: true });
  const clearFilters = () => update({ programId: '', page: 1 });

  if (risk.isError && !risk.data) {
    return (
      <PageContainer title={PAGE_TITLE} description={PAGE_DESCRIPTION} titleHelp={PAGE_HELP}>
        {risk.error?.status === 403 ? <Forbidden /> : <LoadError onRetry={risk.refetch} />}
      </PageContainer>
    );
  }

  const total = risk.data?.total ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / COMBINED_RISK_PAGE_SIZE));

  return (
    <PageContainer title={PAGE_TITLE} description={PAGE_DESCRIPTION} titleHelp={PAGE_HELP}>
      {risk.data && !risk.data.overdueSignalEvaluated && (
        <Notice tone="neutral" role="status">
          El cobro no está activado: las cuotas vencidas no se tienen en cuenta.
        </Notice>
      )}
      {risk.data?.includesImportedData && <p className="text-size-13 text-ink-faint">Incluye alumnos importados del legajo anterior.</p>}
      {risk.data?.insufficientData && <p className="text-size-13 text-ink-faint">Con pocos alumnos, las conclusiones no son confiables.</p>}
      <DataTable
        manual
        compact
        columns={columns}
        data={risk.data?.items}
        getRowId={(item) => String(item.studentId)}
        isLoading={risk.isLoading}
        isFetching={risk.isFetching && !risk.isLoading}
        isError={risk.isError}
        onRetry={risk.refetch}
        errorMessage="No pudimos cargar el listado."
        caption="Alumnos con riesgo combinado"
        minWidth={800}
        columnFilters={filters.programId ? [{ id: 'program', value: [filters.programId] }] : []}
        onColumnFiltersChange={(next) => update({ programId: next.find((filter) => filter.id === 'program')?.value[0] ?? '', page: 1 })}
        facets={facets}
        pagination={{ page: filters.page, totalPages, totalCount: total, pageSize: COMBINED_RISK_PAGE_SIZE }}
        onPageChange={(page) => update({ page })}
        onRowClick={(item) => navigate(`${basePath}/alumnos/${item.studentId}`)}
        emptyState={
          filters.programId ? (
            <EmptyState variant="filtered" title="No hay alumnos con este filtro" description="Probá con otra carrera o quitá el filtro." onClearFilters={clearFilters} />
          ) : (
            <EmptyState
              icon={<CircleCheck className="size-8 text-success-ink" aria-hidden="true" />}
              title="Ningún alumno con dos o más señales"
              description="Nadie acumula señales de riesgo en este momento."
            />
          )
        }
      />
    </PageContainer>
  );
}
