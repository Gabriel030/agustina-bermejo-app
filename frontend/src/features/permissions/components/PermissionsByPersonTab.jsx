import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQueries } from '@tanstack/react-query';
import { Lock, SearchX } from 'lucide-react';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip';
import { personPermissionsQuery } from '@/features/identity';
import { useStaffDirectory } from '@/features/permissions/hooks/useStaffDirectory';
import { DIRECTOR_ROLE } from '@/features/permissions/lib/permissionGrid';
import { staffFullName } from '@/features/permissions/lib/roleChange';
import { useRoleLabel } from '@/features/permissions/lib/roleCatalog';
import { useCan } from '@/hooks/useCan';

const ROW_BUTTON = 'min-h-11 md:min-h-8';
const DIRECTOR_LOCK_TOOLTIP = 'El rol del ADMIN no se puede cambiar.';

function PersonRowActions({ person, editable, onChangeRole, onViewPermissions }) {
  const locked = person.roles.includes(DIRECTOR_ROLE);
  return (
    <div className="flex flex-wrap items-center gap-2">
      {editable &&
        (locked ? (
          <Tooltip>
            <TooltipTrigger asChild>
              <span tabIndex={0} aria-label={`${DIRECTOR_LOCK_TOOLTIP} Rol bloqueado`} className="inline-flex min-h-11 items-center gap-1.5 rounded-control px-3 text-size-13 font-semibold text-ink-soft md:min-h-8">
                <Lock className="size-4" aria-hidden="true" />
                Rol bloqueado
              </span>
            </TooltipTrigger>
            <TooltipContent>{DIRECTOR_LOCK_TOOLTIP}</TooltipContent>
          </Tooltip>
        ) : (
          <Button type="button" variant="outline" className={ROW_BUTTON} aria-label={`Cambiar rol de ${staffFullName(person)}`} onClick={() => onChangeRole(person)}>
            Cambiar rol
          </Button>
        ))}
      <Button type="button" variant="ghost" className={ROW_BUTTON} aria-label={`Ver permisos de ${staffFullName(person)}`} onClick={() => onViewPermissions(person)}>
        Ver permisos
      </Button>
    </div>
  );
}

function CustomizedPermissionsPill({ person }) {
  const canRead = useCan('identity.read_person_permissions');
  const results = useQueries({
    queries: (canRead ? person.roles.filter((role) => role !== DIRECTOR_ROLE) : []).map((role) => personPermissionsQuery(person.id, role)),
  });
  const count = results.reduce((total, result) => total + (result.data?.permissions.filter((permission) => permission.extension).length ?? 0), 0);
  if (count === 0) return null;
  const label = count === 1 ? '1 personalizado' : `${count} personalizados`;
  return (
    <Link to={`/personal/${person.id}?tab=permisos`} aria-label={`${label}: ver en la ficha de ${staffFullName(person)}`} className="inline-flex min-h-11 items-center md:min-h-8">
      <StatusPill tone="accent">{label}</StatusPill>
    </Link>
  );
}

export function PermissionsByPersonTab({ editable, onChangeRole, onViewPermissions }) {
  const roleLabel = useRoleLabel();
  const [search, setSearch] = useState('');
  const directory = useStaffDirectory({ search });
  const people = directory.data ?? [];

  let body;
  if (directory.isLoading) {
    body = (
      <div role="status" aria-busy="true" aria-label="Cargando personas" className="flex flex-col gap-2 p-4">
        {Array.from({ length: 5 }, (_, index) => (
          <Skeleton key={index} className="h-12 w-full" />
        ))}
      </div>
    );
  } else if (directory.error) {
    body = <LoadErrorState error={directory.error} resource="el personal" onRetry={() => directory.refetch()} />;
  } else if (people.length === 0) {
    body = (
      <EmptyState
        icon={<SearchX className="mx-auto size-6 text-ink-faint" aria-hidden="true" />}
        title={search.trim() ? 'No hay personas que coincidan' : 'Todavía no hay personal cargado'}
        description={search.trim() ? 'Probá con otro nombre, apellido o DNI.' : undefined}
        className="py-12"
      />
    );
  } else {
    body = (
      <ul aria-label="Personal y su rol">
        {people.map((person) => (
          <li key={person.id} className="flex flex-col gap-2 border-b border-border px-4 py-3 last:border-b-0 md:flex-row md:items-center md:justify-between">
            <div className="flex min-w-0 flex-col gap-0.5">
              <b className="text-size-14 text-ink">{staffFullName(person)}</b>
              <span className="text-size-12 text-ink-faint">DNI {person.dni}</span>
            </div>
            <div className="flex flex-wrap items-center gap-3">
              <StatusPill tone="neutral">{person.roles.map((role) => roleLabel(role)).join(' · ')}</StatusPill>
              <CustomizedPermissionsPill person={person} />
              <PersonRowActions person={person} editable={editable} onChangeRole={onChangeRole} onViewPermissions={onViewPermissions} />
            </div>
          </li>
        ))}
      </ul>
    );
  }

  return (
    <div className="flex flex-col gap-4">
      <Buscador value={search} onChange={setSearch} placeholder="Buscar por nombre, apellido o DNI" ariaLabel="Buscar personas" className="min-w-60 md:max-w-sm" />
      <Card className="overflow-clip p-0" role="region" aria-label="Personal por rol">
        {body}
      </Card>
    </div>
  );
}
