import { useState } from 'react';
import { AlertTriangle, ChevronRight, Info } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { StatusPill } from '@/components/StatusPill';
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip';
import { cn } from '@/lib/utils';
import { Paginador } from '@/components/Paginador';
import { DEFAULT_PAGE_SIZE } from '@/lib/pagination';
import { PermissionCell } from '@/features/permissions/components/PermissionCell';
import { SENSITIVE_TOOLTIP, moduleLabel, pluralize } from '@/features/permissions/lib/permissionGrid';

export const GRID_COLUMNS = 'md:grid md:grid-cols-[minmax(260px,1fr)_repeat(var(--role-count),108px)] md:items-center';

export function PermissionModuleSection({ module, roles, permissions, open, editable, onToggleOpen, draft, personRoles, differences }) {
  const total = module.permissions.length;
  const sensitiveCount = module.permissions.filter((permission) => permission.sensitive).length;
  const [page, setPage] = useState(1);
  const totalPages = Math.max(1, Math.ceil(permissions.length / DEFAULT_PAGE_SIZE));
  const currentPage = Math.min(page, totalPages);
  const pagePermissions = permissions.slice((currentPage - 1) * DEFAULT_PAGE_SIZE, currentPage * DEFAULT_PAGE_SIZE);
  const panelId = `permission-module-${module.module}`;

  return (
    <section className="border-b border-border last:border-b-0" aria-label={moduleLabel(module.module)}>
      <div className={cn(GRID_COLUMNS, open && 'border-b border-border md:sticky md:top-0 md:z-1 md:bg-surface')}>
        <Button
          type="button"
          variant="ghost"
          aria-expanded={open}
          aria-controls={panelId}
          onClick={onToggleOpen}
          className="h-auto min-h-14 w-full justify-start gap-2.5 rounded-none px-3 py-2 text-left whitespace-normal aria-expanded:bg-transparent hover:bg-row-hover"
        >
          <ChevronRight className={cn('size-4 shrink-0 text-ink-faint transition-transform motion-reduce:transition-none', open && 'rotate-90')} aria-hidden="true" />
          <span className="flex min-w-0 flex-col gap-0.5">
            <b className="text-size-14 text-ink">{moduleLabel(module.module)}</b>
            <span className="text-size-12 text-ink-faint">
              {pluralize(total, 'permiso', 'permisos')}
              {permissions.length !== total && ` · ${permissions.length} coinciden`}
              {sensitiveCount > 0 && ` · ${pluralize(sensitiveCount, 'sensible', 'sensibles')}`}
            </span>
          </span>
        </Button>
        <div className="flex flex-wrap gap-x-4 gap-y-1.5 pb-3 pl-12 pr-3 md:contents">
          {roles.map((role) => {
            const granted = module.permissions.filter((permission) => draft.isGranted(role.id, permission.code)).length;
            const changed = module.permissions.some((permission) => draft.hasChanged(role.id, permission.code));
            return (
              <div key={role.id} className={cn('flex items-center gap-1.5 md:flex-col md:gap-1 md:py-1.5', personRoles?.includes(role.id) && 'rounded-control bg-accent-soft')}>
                <span className="text-size-12 text-ink-soft md:hidden">{role.label}</span>
                <span className={cn('text-size-13 font-bold tabular-nums', changed && 'text-primary')}>
                  {granted}
                  <small className="font-medium text-ink-faint"> de {total}</small>
                </span>
              </div>
            );
          })}
        </div>
      </div>
      {open && (
        <div id={panelId}>
          {sensitiveCount > 0 && (
            <div className="flex items-start gap-2.5 bg-accent-soft px-3.5 py-3 text-size-13 text-ink-soft">
              <Info className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
              <p>
                Los permisos <b>sensibles</b> se pueden delegar; cada cambio se audita como evento destacado.
              </p>
            </div>
          )}
          {pagePermissions.map((permission) => (
            <div key={permission.code} className={cn('border-t border-border px-3 py-2.5 hover:bg-row-hover md:px-0 md:py-0', GRID_COLUMNS)}>
              <div className="flex min-w-0 flex-col gap-0.5 pb-2 md:py-2 md:pl-11 md:pr-2">
                <span className="flex flex-wrap items-center gap-2 text-size-13 font-semibold text-ink">
                  {permission.description}
                  {permission.sensitive && (
                    <Tooltip>
                        <TooltipTrigger asChild>
                          <span tabIndex={0} aria-label={SENSITIVE_TOOLTIP} className="rounded-full focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)">
                            <StatusPill tone="warning" icon={AlertTriangle}> Sensible
                            </StatusPill>
                          </span>
                        </TooltipTrigger>
                        <TooltipContent>{SENSITIVE_TOOLTIP}</TooltipContent>
                    </Tooltip>
                  )}
                </span>
              </div>
              <div className="grid grid-cols-2 gap-1.5 md:contents">
                {roles.map((role) => (
                  <PermissionCell
                    key={role.id}
                    permission={permission}
                    role={role.id}
                    roleName={role.label}
                    difference={differences?.get(role.id)?.get(permission.code)}
                    granted={draft.isGranted(role.id, permission.code)}
                    changed={draft.hasChanged(role.id, permission.code)}
                    editable={editable}
                    onToggle={draft.toggle}
                  />
                ))}
              </div>
            </div>
          ))}
          <Paginador
            page={currentPage}
            totalPages={totalPages}
            onChange={setPage}
            total={permissions.length}
            pageSize={DEFAULT_PAGE_SIZE}
          />
        </div>
      )}
    </section>
  );
}
