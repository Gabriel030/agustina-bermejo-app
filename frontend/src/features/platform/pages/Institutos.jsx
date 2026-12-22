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
import { useInstitutes } from '@/features/platform/hooks/useInstitutes';
import { buildInstituteColumns } from '@/features/platform/components/instituteColumns';
import { RegisterInstituteDialog } from '@/features/platform/components/RegisterInstituteDialog';
import { CredentialDialog } from '@/features/platform/components/CredentialDialog';
import { ENVIRONMENT_LABELS, PLATFORM_BASE_PATH } from '@/features/platform/lib/instituteView';

const DEFAULT_ENVIRONMENT = 'PROD';
const TITLE = 'Institutos';
const DESCRIPTION = 'Estado de conexión y módulos de cada instituto.';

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
  const [state, setState] = useState(null);
  const [columnFilters, setColumnFilters] = useState([]);
  const [registering, setRegistering] = useState(false);
  const [registered, setRegistered] = useState(null);
  const columns = useMemo(() => buildInstituteColumns(PLATFORM_BASE_PATH), []);
  const institutes = useMemo(() => query.data ?? [], [query.data]);
  const needle = search.trim().toLowerCase();
  const connected = institutes.filter((institute) => institute.connectionState === 'CONNECTED').length;
  const offline = institutes.filter((institute) => institute.connectionState === 'OFFLINE').length;
  const rows = useMemo(
    () => institutes.filter((institute) => matches(institute, needle) && (!state || institute.connectionState === state)),
    [institutes, needle, state],
  );
  const activeFilters = countActiveFilters(columnFilters) + (needle ? 1 : 0) + (state ? 1 : 0);
  const clearFilters = () => {
    setSearch('');
    setState(null);
    setColumnFilters([]);
  };
  const countOf = (value) => (query.data ? value : '–');
  const registerAction = (
    <Button className="min-h-11" onClick={() => setRegistering(true)}>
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
      {!isEmpty && (
        <KpiSegmentedGroup label="Filtrar por estado de conexión">
          <KpiFilterChip variant="segmented" label="Todos" count={countOf(institutes.length)} pressed={!state} onClick={() => setState(null)} />
          <KpiFilterChip variant="segmented" label="Conectados" count={countOf(connected)} pressed={state === 'CONNECTED'} onClick={() => setState(state === 'CONNECTED' ? null : 'CONNECTED')} />
          <KpiFilterChip variant="segmented" label="Sin conexión" count={countOf(offline)} pressed={state === 'OFFLINE'} onClick={() => setState(state === 'OFFLINE' ? null : 'OFFLINE')} />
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
          minWidth={980}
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
                  <Button className="min-h-11" onClick={() => setRegistering(true)}>
                    Registrar instituto
                  </Button>
                }
              />
            )
          }
        />
      </div>
      <RegisterInstituteDialog
        open={registering}
        onClose={() => setRegistering(false)}
        onRegistered={(result) => {
          setRegistering(false);
          setRegistered(result);
        }}
      />
      <CredentialDialog registered={registered} onClose={() => setRegistered(null)} />
    </PageContainer>
  );
}
