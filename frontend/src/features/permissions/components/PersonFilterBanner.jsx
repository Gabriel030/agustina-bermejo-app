import { UserRound } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { DIRECTOR_ROLE } from '@/features/permissions/lib/permissionGrid';
import { staffFullName, staffRolesLabel } from '@/features/permissions/lib/roleChange';
import { useRoleLabel } from '@/features/permissions/lib/roleCatalog';

export function PersonFilterBanner({ person, editable, onChangeRole, onClearFilter }) {
  const labelOf = useRoleLabel();
  const canChangeRole = editable && !person.roles.includes(DIRECTOR_ROLE);
  return (
    <div role="region" aria-label="Filtro por persona" className="flex flex-wrap items-center gap-3 rounded-card bg-accent-soft px-3.5 py-3 text-size-13 text-ink">
      <UserRound className="size-4 shrink-0 text-primary" aria-hidden="true" />
      <p className="min-w-0 flex-1">
        Mostrando los permisos de <b>{staffFullName(person)}</b>, que tiene {person.roles.length > 1 ? 'los roles' : 'el rol'} <b>{staffRolesLabel(person.roles, labelOf)}</b>.{person.roles.length > 1 ? ' Usa uno por vez: sus permisos no se suman.' : ''} Si editás un permiso, cambia el del rol, no el de la persona.
      </p>
      <div className="flex flex-wrap gap-2">
        {canChangeRole && (
          <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={() => onChangeRole(person)}>
            Cambiar rol
          </Button>
        )}
        <Button type="button" variant="ghost" className="min-h-11 md:min-h-8" onClick={onClearFilter}>
          Quitar filtro
        </Button>
      </div>
    </div>
  );
}
