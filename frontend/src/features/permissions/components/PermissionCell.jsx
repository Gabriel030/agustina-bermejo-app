import { Check, Lock, Minus } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import { DIFFERENCE_LABELS, DIRECTOR_ROLE } from '@/features/permissions/lib/roleCatalog';
import { roleLabel } from '@/lib/activeRole';

export function PermissionCell({ permission, role, granted, changed, editable, onToggle, roleName = roleLabel(role), difference }) {
  const differenceLabel = DIFFERENCE_LABELS[difference];
  const baseLabel = `${permission.description} — ${roleName}`;
  const label = differenceLabel ? `${baseLabel} (${differenceLabel.toLowerCase()} sobre la base)` : baseLabel;
  let control;
  if (role === DIRECTOR_ROLE && (permission.fixedToDirector || permission.directorIrrevocable)) {
    control = (
      <span role="img" aria-label={`${label}: no se le puede quitar al ADMIN`} title="No se le puede quitar al ADMIN: evita que quede sin acceso" className="grid min-h-11 min-w-11 place-items-center text-ink-soft">
        <Lock className="size-4" aria-hidden="true" />
      </span>
    );
  } else if (permission.fixedToDirector) {
    control = (
      <span role="img" aria-label={`${label}: exclusivo del ADMIN, no se puede delegar`} title="Exclusivo del ADMIN: no se puede delegar" className="grid min-h-11 min-w-11 place-items-center text-ink-faint">
        <Minus className="size-4" aria-hidden="true" />
      </span>
    );
  } else if (!editable) {
    control = (
      <span role="img" aria-label={`${label}: ${granted ? 'tiene el permiso' : 'no lo tiene'}`} className={cn('grid min-h-11 min-w-11 place-items-center', granted ? 'text-success' : 'text-ink-faint')}>
        {granted ? <Check className="size-4" aria-hidden="true" /> : <Minus className="size-4" aria-hidden="true" />}
      </span>
    );
  } else {
    control = (
      <Button
        type="button"
        variant="ghost"
        role="checkbox"
        aria-checked={granted}
        aria-label={label}
        onClick={() => onToggle(role, permission.code)}
        className="size-11"
      >
        <span
          className={cn(
            'grid size-5.5 place-items-center rounded-control border-[1.5px] transition-colors motion-reduce:transition-none',
            granted ? 'border-primary bg-primary text-on-accent' : 'border-ink-faint bg-surface text-transparent',
          )}
        >
          <Check className="size-3.5" strokeWidth={3} aria-hidden="true" />
        </span>
      </Button>
    );
  }

  return (
    <div className={cn('flex items-center justify-between rounded-control border border-border pl-3 pr-1 md:justify-center md:rounded-none md:border-0 md:px-0 md:self-stretch', changed && 'border-primary bg-accent-soft md:border-0')}>
      <span className="text-size-13 font-semibold text-ink-soft md:hidden">{roleName}</span>
      <span className="flex flex-col items-center">
        {control}
        {differenceLabel && (
          <span aria-hidden="true" className={cn('text-size-12 font-bold', difference === 'ADDED' ? 'text-success' : 'text-danger-ink')}>
            {differenceLabel}
          </span>
        )}
      </span>
    </div>
  );
}
