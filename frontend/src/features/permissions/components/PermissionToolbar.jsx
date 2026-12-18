import { Buscador } from '@/components/Buscador';
import { Button } from '@/components/ui/button';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { RolePermissionFilter } from '@/features/permissions/components/RolePermissionFilter';
import { moduleLabel } from '@/features/permissions/lib/permissionGrid';

export function PermissionToolbar({ modules, query, onQueryChange, moduleFilter, onModuleFilterChange, allOpen, onToggleAll, shown, total, roles, roleFilters, onRoleFilterChange }) {
  return (
    <div className="flex flex-wrap items-center gap-2.5">
      <Buscador value={query} onChange={onQueryChange} placeholder="Buscar un permiso…" ariaLabel="Buscar permisos" className="max-md:order-1" />
      <span className="text-size-12 tabular-nums text-ink-faint max-md:order-2" aria-live="polite">
        {shown} de {total} permisos
      </span>
      <NativeSelect value={moduleFilter} onChange={(event) => onModuleFilterChange(event.target.value)} aria-label="Filtrar por módulo" className="w-full md:w-auto md:min-w-48 max-md:order-3">
        <NativeSelectOption value="">Todos los módulos</NativeSelectOption>
        {modules.map((module) => (
          <NativeSelectOption key={module.module} value={module.module}>
            {moduleLabel(module.module)}
          </NativeSelectOption>
        ))}
      </NativeSelect>
      <Button className="min-h-11 md:ml-auto md:min-h-8 max-md:order-5" type="button" variant="ghost" onClick={onToggleAll}>
        {allOpen ? 'Contraer todo' : 'Expandir todo'}
      </Button>
      <div className="flex w-full flex-wrap items-center gap-2 md:hidden max-md:order-4" role="group" aria-label="Filtrar permisos por rol">
        {roles.map((role) => (
          <RolePermissionFilter key={role.id} role={role} triggerLabel={role.label} selected={roleFilters[role.id]} onChange={(value) => onRoleFilterChange(role.id, value)} />
        ))}
      </div>
    </div>
  );
}
