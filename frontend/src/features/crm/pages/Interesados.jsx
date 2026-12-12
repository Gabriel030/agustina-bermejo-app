import { useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Breadcrumb } from '@/components/Breadcrumb';
import { Buscador } from '@/components/Buscador';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { Label } from '@/components/ui/label';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Paginador } from '@/components/Paginador';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { useAuth } from '@/context/AuthContext';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { ProspectPanel } from '@/features/crm/components/ProspectPanel';
import { useAssignableStaff, useCrmProspects } from '@/features/crm/hooks/useProspectCrm';
import { SOURCE_LABEL, STAGE_LABEL, STAGE_TONE, fullName, totalPagesOf } from '@/features/crm/lib/prospectCrm';

const MANAGE_PERMISSION = 'enrollment.manage_prospects';
const FILTER_CLASS = 'w-full md:w-48 max-md:[&_select]:h-11';

function buildColumns() {
  return [
    {
      id: 'name',
      header: 'Interesado',
      accessorFn: fullName,
      enableSorting: false,
      meta: { stickyStart: true, cardTitle: true, headerClassName: 'min-w-[200px]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <span className="font-heading text-size-14 font-semibold leading-tight text-ink">{fullName(row.original)}</span>
          <span className="text-size-12 text-ink-faint">{row.original.email}</span>
        </div>
      ),
    },
    {
      id: 'stage',
      header: 'Etapa',
      accessorFn: (prospect) => STAGE_LABEL[prospect.stage],
      enableSorting: false,
      cell: ({ row }) => <StatusPill tone={STAGE_TONE[row.original.stage] ?? 'neutral'}>{STAGE_LABEL[row.original.stage] ?? row.original.stage}</StatusPill>,
    },
    {
      id: 'source',
      header: 'Origen',
      accessorFn: (prospect) => SOURCE_LABEL[prospect.source] ?? '—',
      enableSorting: false,
      cell: ({ row }) => <span className="text-size-13 text-ink">{SOURCE_LABEL[row.original.source] ?? '—'}</span>,
    },
    {
      id: 'assignee',
      header: 'Responsable',
      accessorFn: (prospect) => prospect.assignedPersonName ?? 'Sin asignar',
      enableSorting: false,
      cell: ({ row }) =>
        row.original.assignedPersonName ? (
          <span className="text-size-13 text-ink">{row.original.assignedPersonName}</span>
        ) : (
          <span className="text-size-13 text-ink-faint">Sin asignar</span>
        ),
    },
    {
      id: 'documents',
      header: 'Documentación',
      accessorFn: (prospect) => prospect.missingDocuments.length,
      enableSorting: false,
      cell: ({ row }) =>
        row.original.missingDocuments.length === 0 ? (
          <span className="text-size-13 text-success">Completa</span>
        ) : (
          <span className="text-size-13 text-warning-ink">Faltan {row.original.missingDocuments.length}</span>
        ),
    },
  ];
}

export function Interesados() {
  const { usuario } = useAuth();
  const { permissionCodes } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_PERMISSION) ?? false;
  const currentPersonId = usuario?.id ?? null;
  const [searchParams] = useSearchParams();
  const [search, setSearch] = useState(searchParams.get('search') ?? '');
  const [stage, setStage] = useState('');
  const [source, setSource] = useState('');
  const [assignedPersonId, setAssignedPersonId] = useState('');
  const [mineOnly, setMineOnly] = useState(false);
  const [page, setPage] = useState(1);
  const [selectedId, setSelectedId] = useState(() => Number(searchParams.get('open')) || null);
  const basePath = useReviewBasePath();

  const effectiveAssignee = mineOnly ? currentPersonId : assignedPersonId;
  const prospects = useCrmProspects({ search: search.trim(), stage, source, assignedPersonId: effectiveAssignee, page: page - 1 });
  const staff = useAssignableStaff();
  const items = prospects.data?.items;
  const selected = useMemo(() => {
    if (!selectedId) return null;
    const found = items?.find((item) => item.id === selectedId);
    if (found) return { ...found, displayName: fullName(found) };
    return { id: selectedId, displayName: searchParams.get('name') ?? 'Interesado' };
  }, [items, selectedId, searchParams]);
  const assignees = useMemo(() => {
    if (staff.data) return staff.data;
    return usuario ? [{ id: usuario.id, nombre: usuario.nombre, apellido: usuario.apellido }] : [];
  }, [staff.data, usuario]);
  const columns = useMemo(() => buildColumns(), []);
  const isFiltered = Boolean(search.trim() || stage || source || assignedPersonId || mineOnly);

  function resetPage(setter) {
    return (value) => {
      setter(value);
      setPage(1);
    };
  }

  function clearFilters() {
    setSearch('');
    setStage('');
    setSource('');
    setAssignedPersonId('');
    setMineOnly(false);
    setPage(1);
  }

  if (prospects.isError && !prospects.data) {
    return (
      <PageContainer title="Interesados">
        <Breadcrumb items={[{ label: 'CRM' }, { label: 'Interesados' }]} />
        {prospects.error?.status === 403 ? <CrmNoAccess /> : <LoadErrorState error={prospects.error} onRetry={prospects.refetch} resource="los interesados" />}
      </PageContainer>
    );
  }

  return (
    <PageContainer
      title="Interesados"
      description="Personas que preguntaron por una carrera o curso y todavía no se inscribieron."
      action={
        canManage ? (
          <Button asChild className="max-md:h-11">
            <Link to={`${basePath}/alumnos/nuevo`}>Nuevo interesado</Link>
          </Button>
        ) : null
      }
    >
      <Breadcrumb items={[{ label: 'CRM' }, { label: 'Interesados' }]} />
      <Card className="flex flex-col gap-3 p-3 md:p-4">
        <div className="flex flex-wrap items-end gap-3">
          <Buscador value={search} onChange={resetPage(setSearch)} placeholder="Buscar por nombre o email" ariaLabel="Buscar interesados" className="max-md:h-11" />
          <div className="flex flex-col gap-1">
            <Label htmlFor="filter-stage">Etapa</Label>
            <NativeSelect id="filter-stage" className={FILTER_CLASS} value={stage} onChange={(e) => resetPage(setStage)(e.target.value)}>
              <NativeSelectOption value="">Todas</NativeSelectOption>
              {Object.entries(STAGE_LABEL).map(([value, label]) => (
                <NativeSelectOption key={value} value={value}>{label}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          <div className="flex flex-col gap-1">
            <Label htmlFor="filter-source">Origen</Label>
            <NativeSelect id="filter-source" className={FILTER_CLASS} value={source} onChange={(e) => resetPage(setSource)(e.target.value)}>
              <NativeSelectOption value="">Todos</NativeSelectOption>
              {Object.entries(SOURCE_LABEL).map(([value, label]) => (
                <NativeSelectOption key={value} value={value}>{label}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          <div className="flex flex-col gap-1">
            <Label htmlFor="filter-assignee">Responsable</Label>
            <NativeSelect id="filter-assignee" className={FILTER_CLASS} value={assignedPersonId} disabled={mineOnly} onChange={(e) => resetPage(setAssignedPersonId)(e.target.value)}>
              <NativeSelectOption value="">Todos</NativeSelectOption>
              {assignees.map((person) => (
                <NativeSelectOption key={person.id} value={person.id}>{person.apellido}, {person.nombre}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          <Button type="button" variant={mineOnly ? 'default' : 'outline'} className="h-11 md:h-8" aria-pressed={mineOnly} onClick={() => resetPage(setMineOnly)(!mineOnly)}>
            Mis interesados
          </Button>
        </div>
        <DataTable
          compact
          columns={columns}
          data={prospects.data?.items}
          getRowId={(prospect) => String(prospect.id)}
          minWidth={760}
          isLoading={prospects.isLoading}
          isError={prospects.isError}
          onRetry={prospects.refetch}
          errorMessage="No pudimos cargar los interesados"
          onRowClick={(prospect) => setSelectedId(prospect.id)}
          emptyState={
            isFiltered ? (
              <EmptyState
                title="Ningún interesado coincide"
                description="Probá con otros filtros o borrá la búsqueda."
                action={<Button variant="outline" className="max-md:h-11" onClick={clearFilters}>Borrar filtros</Button>}
              />
            ) : (
              <EmptyState
                icon="🙋"
                title="Todavía no hay interesados"
                description="Cuando se registre un interesado va a aparecer acá."
              />
            )
          }
        />
        <Paginador page={page} totalPages={totalPagesOf(prospects.data)} onChange={setPage} />
      </Card>
      <ProspectPanel
        prospect={selected}
        assignees={assignees}
        canManage={canManage}
        currentPersonId={currentPersonId}
        onClose={() => setSelectedId(null)}
      />
    </PageContainer>
  );
}
