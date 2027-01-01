import { isCustomRole } from '@/lib/activeRole';
import { useRoleCatalog } from '@/hooks/useRoleCatalog';
import { useCallback, useMemo, useState } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { UserPlus } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { AccountStatusPill } from '@/features/identity/components/AccountStatusPill';
import { awaitsInvitation } from '@/features/identity/lib/accountStatus';
import { formatearFecha } from '@/lib/comisiones';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { usePersonal } from '@/features/identity/hooks/usePersonal';
import { useCrearPersonal } from '@/features/identity/hooks/useAccionesPersonal';
import { AltaPersonalModal } from '@/features/identity/components/AltaPersonalModal';

const TABS = [
  { id: 'activos', label: 'Activos', params: { status: 'ACTIVE' } },
  { id: 'bajas', label: 'Bajas', params: { status: 'INACTIVE' } },
];

const ETIQUETA_ROL = {
  DOCENTE: 'Docente',
  PRECEPTOR: 'Preceptor',
  ADMINISTRATIVO: 'Administrativo',
  SUBDIRECTOR: 'Subdirector',
};

const rolesLabel = (roles, labelOf) => roles.map((role) => ETIQUETA_ROL[role] ?? labelOf(role)).join(' · ');

function roleOptionsOf(people, labelOf) {
  const counts = new Map();
  people.forEach((person) => person.roles.forEach((role) => counts.set(role, (counts.get(role) ?? 0) + 1)));
  return [...counts].map(([value, count]) => ({ value, count, label: rolesLabel([value], labelOf) }));
}

function filterByAnyRole(row, _columnId, selectedRoles) {
  return !Array.isArray(selectedRoles) || row.original.roles.some((role) => selectedRoles.includes(role));
}

filterByAnyRole.autoRemove = (value) => !Array.isArray(value);

function createStaffErrorMessage(err) {
  if (err?.code === 'EMAIL_ALREADY_EXISTS') return 'Ese correo ya lo usa otra persona. Cargá uno distinto.';
  if (err?.code === 'DNI_ALREADY_EXISTS') return 'Ya existe una persona con ese DNI o ese email.';
  if (err?.status === 403) return 'No tenés permiso para dar de alta personal con ese rol.';
  if (err?.status === 400) return 'Revisá los datos: completá los campos obligatorios y usá un email válido.';
  return 'No se pudo dar de alta al personal. Intentá de nuevo.';
}

function fullName(person) {
  return `${person.apellido}, ${person.nombre}`;
}

function normalizeText(value) {
  return String(value ?? '').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}

function matchesNameOrEmail(person, term) {
  const needle = normalizeText(term);
  return normalizeText(`${person.nombre} ${person.apellido} ${person.apellido} ${person.nombre} ${person.email}`).includes(needle);
}

function dateColumn({ id, header, filterTitle, accessorKey }) {
  return {
    id,
    header,
    accessorFn: (person) => person[accessorKey],
    meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle },
    cell: ({ row }) => (
      <span className="text-size-13 text-ink-soft">{formatearFecha(row.original[accessorKey]) ?? '—'}</span>
    ),
  };
}

function buildColumns({ withDni, roleOptions, labelOf }) {
  return [
    {
      id: 'person',
      header: 'Persona',
      accessorFn: fullName,
      meta: { cardTitle: true, headerClassName: 'min-w-[220px]', filterable: true, filterType: 'text', filterTitle: 'persona' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <span className="font-heading text-size-14 font-semibold leading-tight text-ink">{fullName(row.original)}</span>
          <span className="break-all text-size-12 text-ink-faint">{row.original.email}</span>
          {row.original.status === 'ACTIVE' && awaitsInvitation(row.original) && (
            <span className="mt-1"><AccountStatusPill status={row.original.accountStatus} /></span>
          )}
        </div>
      ),
    },
    ...(withDni
      ? [
          {
            id: 'dni',
            header: 'DNI',
            accessorFn: (person) => person.dni,
            meta: { filterable: true, filterType: 'text', filterTitle: 'DNI' },
            cell: ({ row }) => <span className="font-mono text-size-13 text-ink-soft">{row.original.dni}</span>,
          },
        ]
      : []),
    {
      id: 'role',
      header: 'Rol',
      accessorFn: (person) => rolesLabel(person.roles, labelOf),
      filterFn: filterByAnyRole,
      meta: { filterable: true, filterTitle: 'rol', filterOptions: roleOptions },
      cell: ({ row }) => <StatusPill tone="neutral">{rolesLabel(row.original.roles, labelOf)}</StatusPill>,
    },
    ...(withDni
      ? []
      : [
          dateColumn({ id: 'createdAt', header: 'Alta', filterTitle: 'alta', accessorKey: 'createdAt' }),
          dateColumn({ id: 'lastAccessAt', header: 'Último acceso', filterTitle: 'último acceso', accessorKey: 'lastAccessAt' }),
        ]),
  ];
}

export function GestionPersonal() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const { roleBase: rolBase } = useActiveRole();

  const tabDesdeUrl = searchParams.get('tab');
  const tabActivo = TABS.find((t) => t.id === tabDesdeUrl) ? tabDesdeUrl : 'activos';
  const [search, setSearch] = useState('');
  const [altaOpen, setAltaOpen] = useState(false);
  const [altaSession, setAltaSession] = useState(0);

  const changeTab = useCallback(
    (tab) => setSearchParams((prev) => { prev.set('tab', tab); return prev; }, { replace: true }),
    [setSearchParams],
  );

  const isDirector = rolBase === 'director';
  const searchTerm = search.trim();
  const tabParams = TABS.find((t) => t.id === tabActivo)?.params ?? {};
  const { data: loaded, isLoading, isError, refetch } = usePersonal({
    ...tabParams,
    search: !isDirector && searchTerm ? searchTerm : undefined,
  });
  const personal = useMemo(
    () => (isDirector && searchTerm ? (loaded ?? []).filter((person) => matchesNameOrEmail(person, searchTerm)) : loaded),
    [isDirector, searchTerm, loaded],
  );
  const activeCount = usePersonal({ status: 'ACTIVE' });
  const inactiveCount = usePersonal({ status: 'INACTIVE' });
  const counts = { activos: activeCount.data?.length, bajas: inactiveCount.data?.length };
  const crearMutation = useCrearPersonal();
  const { labelOf } = useRoleCatalog({ enabled: Boolean(personal?.some((person) => person.roles.some(isCustomRole))) });
  const columns = useMemo(() => buildColumns({ withDni: !isDirector, roleOptions: roleOptionsOf(personal ?? [], labelOf), labelOf }), [isDirector, personal, labelOf]);

  return (
    <PageContainer
      title="Personal"
      description="Docentes, preceptores y administrativos del instituto."
      action={
        <Button
          variant="primary"
          className="max-md:h-11 max-md:w-full"
          onClick={() => {
            setAltaSession((n) => n + 1);
            setAltaOpen(true);
          }}
        >
          <UserPlus className="size-4" aria-hidden="true" />
          {isDirector ? 'Nuevo integrante' : 'Nuevo personal'}
        </Button>
      }
    >
      <KpiSegmentedGroup label="Filtrar por estado">
        {TABS.map((tab) => (
          <KpiFilterChip
            key={tab.id}
            variant="segmented"
            label={tab.label}
            count={counts[tab.id] ?? '–'}
            pressed={tabActivo === tab.id}
            onClick={() => changeTab(tab.id)}
          />
        ))}
      </KpiSegmentedGroup>

      <div className="flex flex-col gap-3">
        <TableToolbar
          search={search}
          onSearchChange={setSearch}
          searchLabel="Buscar personal"
          searchPlaceholder={isDirector ? 'Buscar por nombre o correo' : 'Buscar por nombre, apellido o DNI'}
        />
        <DataTable
          key={tabActivo}
          columns={columns}
          data={personal}
          getRowId={(persona) => String(persona.id)}
          isLoading={isLoading}
          isError={isError}
          onRetry={refetch}
          errorMessage="No pudimos cargar el personal"
          minWidth={720}
          caption="Personal del instituto"
          onRowClick={(persona) => navigate(`/personal/${persona.id}?tab=${tabActivo}`)}
          initialSorting={[{ id: 'person', desc: false }]}
          emptyState={
            <EmptyState
              variant={searchTerm ? 'filtered' : 'initial'}
              title={searchTerm ? 'Nadie coincide con la búsqueda' : tabActivo === 'bajas' ? 'No hay personal dado de baja' : 'Todavía no hay personal'}
              description={searchTerm ? (isDirector ? 'Probá con otro nombre o correo.' : 'Probá con otro nombre, apellido o DNI.') : undefined}
            />
          }
        />
      </div>

      <AltaPersonalModal
        key={altaSession}
        open={altaOpen}
        onClose={() => setAltaOpen(false)}
        onConfirmar={(data) =>
          crearMutation.mutate(data, {
            onSuccess: ({ created, missingRoles }) => {
              setAltaOpen(false);
              const name = `${created?.apellido ?? data.apellido}, ${created?.nombre ?? data.nombre}`;
              if (missingRoles.length > 0) {
                toast.error(
                  `${name} quedó dado de alta solo como ${rolesLabel([data.role])}. No pudimos sumarle ${rolesLabel(missingRoles)}: agregalo desde Roles y permisos.`,
                );
                return;
              }
              toast.success(`${name} quedó dado de alta. Le enviamos un email con su contraseña temporal.`);
            },
            onError: (err) => toast.error(createStaffErrorMessage(err)),
          })
        }
        isPending={crearMutation.isPending}
      />
    </PageContainer>
  );
}
