import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Card } from '@/components/Card';
import { Buscador } from '@/components/Buscador';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { TabCount } from '@/components/TabCount';
import { DataTable } from '@/components/table/DataTable';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { STANDARD_PAGE_SIZE, TALL_ROW_PAGE_SIZE } from '@/lib/pagination';
import { useComisionesDictadas } from '@/features/academic-structure';
import { useMisComisiones, useTeachingSectionProgress } from '@/features/evaluation';
import { buildTeachingRows, searchTeachingRows } from '../lib/teachingInbox';

const ATTENTION_FILTERS = [
  { value: 'all', label: 'Todas' },
  { value: 'attention', label: 'Requieren atención' },
  { value: 'clear', label: 'Al día' },
];

const needsAttention = (row) => row.state.needsAttention;

function applyAttentionFilter(rows, filter) {
  if (filter === 'attention') return rows.filter(needsAttention);
  if (filter === 'clear') return rows.filter((row) => !needsAttention(row));
  return rows;
}

const SECTION_COLUMN = {
  id: 'section',
  header: 'Comisión',
  accessorFn: (row) => `${row.subjectName} ${row.sectionName}`,
  meta: { cardTitle: true, rowHeader: true },
  cell: ({ row }) => (
    <div className="min-w-0">
      <Link to={row.original.destination} className="font-semibold text-ink underline-offset-2 hover:underline">
        {row.original.subjectName} · {row.original.sectionName}
      </Link>
      <div className="text-size-12 font-normal text-ink-faint">
        {[row.original.code, row.original.role].filter(Boolean).join(' · ')}
      </div>
    </div>
  ),
};

const CURRENT_COLUMNS = [
  SECTION_COLUMN,
  {
    id: 'career',
    header: 'Carrera',
    accessorFn: (row) => row.career,
    meta: { filterable: true, filterTitle: 'Carrera' },
  },
  {
    id: 'schedule',
    header: 'Horario y aula',
    accessorFn: (row) => row.schedule.join(', '),
    meta: { filterable: true, filterTitle: 'Horario y aula' },
    cell: ({ row }) => (
      <div>
        {row.original.schedule.length === 0 ? <div className="text-ink-faint">Sin horario</div> : null}
        {row.original.schedule.map((slot) => <div key={slot}>{slot}</div>)}
        {row.original.nextEvaluation && (
          <div className="text-size-12 text-ink-faint">Próximo: {row.original.nextEvaluation}</div>
        )}
      </div>
    ),
  },
  {
    id: 'period',
    header: 'Cursada',
    accessorFn: (row) => row.termEndDate ?? '',
    cell: ({ row }) => <span className="tabular-nums">{row.original.period ?? '—'}</span>,
  },
  {
    id: 'students',
    header: 'Alumnos',
    accessorFn: (row) => row.students ?? 0,
    meta: { filterable: true, filterTitle: 'Alumnos' },
    cell: ({ row }) => (
      <div>
        <div className="tabular-nums">{row.original.students ?? '—'}</div>
        {row.original.repeating > 0 && (
          <div className="text-size-12 text-ink-faint">
            {row.original.repeating} {row.original.repeating === 1 ? 'recursa' : 'recursan'}
          </div>
        )}
      </div>
    ),
  },
  {
    id: 'pending',
    header: 'Pendiente',
    enableSorting: false,
    accessorFn: (row) => row.state.label,
    meta: { filterable: true, filterTitle: 'Pendiente' },
    cell: ({ row }) => (
      <div className="flex flex-col items-start gap-1">
        <StatusPill tone={row.original.state.tone}>{row.original.state.label}</StatusPill>
        {row.original.detail && <span className="text-size-12 text-ink-faint">{row.original.detail}</span>}
        {row.original.state.action && (
          <Link to={row.original.actionTo} className="font-semibold text-primary underline-offset-2 hover:underline">
            {row.original.state.action}
          </Link>
        )}
      </div>
    ),
  },
];

const closureLabel = (row) => (row.closed ? 'Cerrada' : 'Sin cerrar');

const HISTORY_COLUMNS = [
  SECTION_COLUMN,
  {
    id: 'period',
    header: 'Cursada',
    accessorFn: (row) => row.termEndDate ?? '',
    cell: ({ row }) => row.original.period ?? '—',
  },
  {
    id: 'students',
    header: 'Alumnos',
    accessorFn: (row) => row.students ?? 0,
    cell: ({ row }) => row.original.students ?? '—',
  },
  {
    id: 'result',
    header: 'Resultado',
    accessorFn: (row) => row.resultLabel ?? '',
    cell: ({ row }) => row.original.resultLabel ?? '—',
  },
  {
    id: 'closure',
    header: 'Cierre',
    accessorFn: closureLabel,
    meta: { filterable: true, filterTitle: 'Cierre' },
    cell: ({ row }) => (
      <StatusPill tone={row.original.closed ? 'success' : 'warning'}>{closureLabel(row.original)}</StatusPill>
    ),
  },
];

function AttentionFilter({ rows, value, onChange }) {
  const counts = {
    all: rows.length,
    attention: rows.filter(needsAttention).length,
    clear: rows.filter((row) => !needsAttention(row)).length,
  };
  return (
    <KpiSegmentedGroup label="Filtrar comisiones por estado" className="max-sm:flex max-sm:flex-col">
      {ATTENTION_FILTERS.map((filter) => (
        <KpiFilterChip
          key={filter.value}
          variant="segmented"
          label={filter.label}
          count={counts[filter.value]}
          pressed={value === filter.value}
          onClick={() => onChange(filter.value)}
        />
      ))}
    </KpiSegmentedGroup>
  );
}

function SectionList({ rows, columns, initialSorting, emptyTitle, emptyDescription, isLoading, caption, withAttentionFilter = false }) {
  const navigate = useNavigate();
  const isCompactViewport = useMediaQuery('(max-width: 767px)');
  const [query, setQuery] = useState('');
  const [attentionFilter, setAttentionFilter] = useState('all');
  const matches = searchTeachingRows(applyAttentionFilter(rows, attentionFilter), query);

  return (
    <div className="flex flex-col gap-3">
      {withAttentionFilter && <AttentionFilter rows={rows} value={attentionFilter} onChange={setAttentionFilter} />}
      <Buscador
        ariaLabel="Buscar por materia o código"
        placeholder="Buscar por materia o código"
        value={query}
        onChange={setQuery}
      />
      <DataTable
        columns={columns}
        data={matches}
        getRowId={(row) => row.key}
        isLoading={isLoading}
        initialSorting={initialSorting}
        pageSize={isCompactViewport ? TALL_ROW_PAGE_SIZE : STANDARD_PAGE_SIZE}
        minWidth={920}
        caption={caption}
        onRowClick={(row) => navigate(row.destination)}
        emptyState={
          <EmptyState
            title={query ? 'No hay comisiones para mostrar' : emptyTitle}
            description={query ? 'Probá con otra búsqueda.' : emptyDescription}
            className="py-8"
          />
        }
      />
    </div>
  );
}

export function DocenteMisComisiones() {
  const configs = useMisComisiones();
  const sections = useComisionesDictadas();
  const progress = useTeachingSectionProgress();
  const isLoading = configs.isLoading || sections.isLoading || progress.isLoading;

  if (configs.isError || sections.isError) {
    const forbidden = [configs.error, sections.error].some((error) => error?.status === 403);
    return (
      <PageContainer title="Mis comisiones">
        <Card className="p-4">
          <EmptyState
            variant="error"
            title={forbidden ? 'No tenés permiso para ver esta pantalla' : 'No pudimos cargar tus comisiones'}
            description={forbidden ? undefined : 'Puede ser un problema de conexión. Probá de nuevo en un momento.'}
            action={
              forbidden ? undefined : (
                <Button
                  variant="outline"
                  onClick={() => {
                    configs.refetch();
                    sections.refetch();
                  }}
                >
                  Reintentar
                </Button>
              )
            }
          />
        </Card>
      </PageContainer>
    );
  }

  const rows = isLoading ? [] : buildTeachingRows(configs.data ?? [], sections.data ?? [], progress.isError ? undefined : progress.data);
  const current = rows.filter((row) => !row.past);
  const history = rows.filter((row) => row.past);

  return (
    <PageContainer
      title="Mis comisiones"
      description={`Tus comisiones del ciclo ${new Date().getFullYear()}. Entrá a una para pasar lista o cargar notas.`}
    >
      <Tabs defaultValue="current" className="flex flex-col gap-4">
        <TabsList variant="line">
          <TabsTrigger value="current">
            En curso <TabCount count={current.length} />
          </TabsTrigger>
          <TabsTrigger value="history">
            Historial <TabCount count={history.length} />
          </TabsTrigger>
        </TabsList>
        <TabsContent value="current">
          <SectionList
            rows={current}
            columns={CURRENT_COLUMNS}
            withAttentionFilter
            isLoading={isLoading}
            caption="Comisiones en curso"
            emptyTitle="Todavía no tenés comisiones para mostrar"
            emptyDescription="Las comisiones aparecen acá cuando Dirección te las asigna y el ciclo se aprueba. Si ya te asignaron una, puede que su ciclo todavía no esté aprobado."
          />
        </TabsContent>
        <TabsContent value="history">
          <SectionList
            rows={history}
            columns={HISTORY_COLUMNS}
            initialSorting={[{ id: 'period', desc: true }]}
            isLoading={isLoading}
            caption="Historial de comisiones"
            emptyTitle="Todavía no hay comisiones en el historial"
          />
        </TabsContent>
      </Tabs>
    </PageContainer>
  );
}
