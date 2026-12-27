import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Building2, Plus, Puzzle } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { Button } from '@/components/ui/button';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { PlatformOverviewStrip } from '@/features/platform/components/PlatformOverviewStrip';
import { useInstitutes } from '@/features/platform/hooks/useInstitutes';
import { buildInstituteColumns } from '@/features/platform/components/instituteColumns';
import { HEALTH_FILTERS, countByFilter } from '@/features/platform/lib/instanceHealth';
import { ENVIRONMENT_LABELS, PLATFORM_BASE_PATH } from '@/features/platform/lib/instituteView';

const DEFAULT_ENVIRONMENT = 'PROD';
const TITLE = 'Institutos';
const DESCRIPTION = 'Salud, estado de conexión y módulos de cada instituto.';

function matches(institute, needle) {
  if (!needle) return true;
  return `${institute.name} ${institute.webAddress}`.toLowerCase().includes(needle);
}

function PanelDisabled() {
  return (
    <Card className="flex flex-1 flex-col p-12">
      <EmptyState
        icon={Puzzle}
        title="El panel central no está activado en esta instalación"
        description="Para administrar institutos desde acá, activá el modo plataforma en la configuración del servidor."
      />
    </Card>
  );
}

export function Institutos() {
  const navigate = useNavigate();
  const [environment, setEnvironment] = useState(DEFAULT_ENVIRONMENT);
  const query = useInstitutes(environment);
  const [search, setSearch] = useState('');
  const [healthFilter, setHealthFilter] = useState(null);
  const [columnFilters, setColumnFilters] = useState([]);
  const columns = useMemo(() => buildInstituteColumns(PLATFORM_BASE_PATH), []);
  const institutes = useMemo(() => query.data ?? [], [query.data]);
  const needle = search.trim().toLowerCase();
  const attention = countByFilter(institutes, 'ATTENTION');
  const offline = countByFilter(institutes, 'OFFLINE');
  const rows = useMemo(
    () => institutes.filter((institute) => matches(institute, needle) && (!healthFilter || HEALTH_FILTERS[healthFilter](institute))),
    [institutes, needle, healthFilter],
  );
  const activeFilters = countActiveFilters(columnFilters) + (needle ? 1 : 0) + (healthFilter ? 1 : 0);
  const clearFilters = () => {
    setSearch('');
    setHealthFilter(null);
    setColumnFilters([]);
  };
  const toggleHealthFilter = (filter) => setHealthFilter(healthFilter === filter ? null : filter);
  const goToRegister = () => navigate(`${PLATFORM_BASE_PATH}/institutos/nuevo`);
  const countOf = (value) => (query.data ? value : '–');
  const registerAction = (
    <Button className="min-h-11" onClick={() => goToRegister()}>
      <Plus aria-hidden="true" />
      Registrar instituto
    </Button>
  );

  if (query.isError && query.error?.status === 404) {
    return (
      <PageContainer title={TITLE} description={DESCRIPTION}>
        <PanelDisabled />
      </PageContainer>
    );
  }

  const isEmpty = query.isSuccess && institutes.length === 0;

  return (
    <PageContainer title={TITLE} description={DESCRIPTION} action={registerAction}>
      <Tabs value={environment} onValueChange={setEnvironment}>
        <TabsList variant="line" aria-label="Ambiente">
          {Object.entries(ENVIRONMENT_LABELS).map(([value, label]) => (
            <TabsTrigger key={value} value={value}>
              {label}
            </TabsTrigger>
          ))}
        </TabsList>
      </Tabs>
      {!isEmpty && <PlatformOverviewStrip environment={environment} />}
      {!isEmpty && (
        <KpiSegmentedGroup label="Filtrar por estado de salud">
          <KpiFilterChip variant="segmented" label="Todos" count={countOf(institutes.length)} pressed={!healthFilter} onClick={() => setHealthFilter(null)} />
          <KpiFilterChip variant="segmented" label="Con atención" count={countOf(attention)} pressed={healthFilter === 'ATTENTION'} onClick={() => toggleHealthFilter('ATTENTION')} />
          <KpiFilterChip variant="segmented" label="Sin conexión" count={countOf(offline)} pressed={healthFilter === 'OFFLINE'} onClick={() => toggleHealthFilter('OFFLINE')} />
        </KpiSegmentedGroup>
      )}
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={search}
          onSearchChange={setSearch}
          searchLabel="Buscar por nombre o dirección"
          searchPlaceholder="Buscar por nombre o dirección"
          activeFilters={activeFilters}
          onClearFilters={clearFilters}
        />
        <DataTable
          compact
          columns={columns}
          data={rows}
          getRowId={(institute) => String(institute.id)}
          isLoading={query.isLoading}
          isError={query.isError}
          onRetry={query.refetch}
          errorMessage="No pudimos cargar los institutos."
          caption="Institutos"
          minWidth={1100}
          columnFilters={columnFilters}
          onColumnFiltersChange={setColumnFilters}
          onRowClick={(institute) => navigate(`${PLATFORM_BASE_PATH}/institutos/${institute.id}`)}
          emptyState={
            activeFilters > 0 ? (
              <EmptyState variant="filtered" title="No hay institutos con estos filtros" description="Probá con otra búsqueda o quitá los filtros." onClearFilters={clearFilters} />
            ) : (
              <EmptyState
                icon={Building2}
                title={`Todavía no registraste ningún instituto en ${ENVIRONMENT_LABELS[environment].toLowerCase()}`}
                description="Registrá el primero para obtener su credencial."
                action={
                  <Button className="min-h-11" onClick={() => goToRegister()}>
                    Registrar instituto
                  </Button>
                }
              />
            )
          }
        />
      </div>
    </PageContainer>
  );
}
