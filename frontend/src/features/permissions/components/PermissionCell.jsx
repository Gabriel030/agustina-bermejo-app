import { Check, Lock, Minus } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import { DIRECTOR_ROLE, roleLabel } from '@/features/permissions/lib/permissionGrid';

export function PermissionCell({ permission, role, granted, changed, editable, onToggle }) {
  const label = `${permission.description} — ${roleLabel(role)}`;
  let control;
  if (role === DIRECTOR_ROLE && (permission.fixedToDirector || permission.directorIrrevocable)) {
    control = (
      <span role="img" aria-label={`${label}: no se le puede quitar al Director`} title="No se le puede quitar al Director: evita que quede sin acceso" className="grid min-h-11 min-w-11 place-items-center text-ink-soft">
        <Lock className="size-4" aria-hidden="true" />
      </span>
    );
  } else if (permission.fixedToDirector) {
    control = (
      <span role="img" aria-label={`${label}: exclusivo del Director, no se puede delegar`} title="Exclusivo del Director: no se puede delegar" className="grid min-h-11 min-w-11 place-items-center text-ink-faint">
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
      <span className="text-size-13 font-semibold text-ink-soft md:hidden">{roleLabel(role)}</span>
      {control}
    </div>
  );
}
