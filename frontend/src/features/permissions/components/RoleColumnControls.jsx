import { MoreHorizontal, UserCog } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import { pluralize } from '@/features/permissions/lib/permissionGrid';

export function RoleDifferenceCount({ role }) {
  const added = role.addedCount ?? 0;
  const removed = role.removedCount ?? 0;
  if (!added && !removed) return null;
  const label = `${role.label}: ${pluralize(added, 'permiso agregado', 'permisos agregados')} y ${pluralize(removed, 'quitado', 'quitados')} sobre la base`;
  return (
    <span role="img" aria-label={label} title={label} className="flex gap-1.5 text-size-12 font-bold tabular-nums">
      {added > 0 && <span className="text-success">+{added}</span>}
      {removed > 0 && <span className="text-danger-ink">−{removed}</span>}
    </span>
  );
}

export function RoleExtendedPeopleCount({ role }) {
  const count = role.extendedPersonCount ?? 0;
  if (!count) return null;
  const label = `${role.label}: ${pluralize(count, 'persona con permisos propios', 'personas con permisos propios')} sobre este rol`;
  return (
    <span role="img" aria-label={label} title={label} className="flex items-center gap-1 text-size-12 font-bold tabular-nums text-ink-soft">
      <UserCog className="size-3.5" aria-hidden="true" />
      {count}
    </span>
  );
}

export function RoleMenu({ role, onEdit, onRestore, onRemove }) {
  const canRestore = (role.addedCount ?? 0) + (role.removedCount ?? 0) > 0;
  if (role.system && !canRestore) return null;
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button type="button" variant="ghost" className="size-11 md:size-8" aria-label={`Acciones del rol ${role.label}`}>
          <MoreHorizontal className="size-4" aria-hidden="true" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        {!role.system && <DropdownMenuItem onSelect={() => onEdit(role)}>Editar rol</DropdownMenuItem>}
        {canRestore && <DropdownMenuItem onSelect={() => onRestore(role)}>Restaurar base</DropdownMenuItem>}
        {!role.system && <DropdownMenuItem onSelect={() => onRemove(role)}>Quitar rol</DropdownMenuItem>}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
