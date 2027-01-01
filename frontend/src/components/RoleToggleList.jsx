import { Switch } from '@/components/ui/switch';
import { DisabledReason } from '@/components/DisabledReason';
import { Notice } from '@/components/Notice';

const ROLE_DESCRIPTIONS = {
  ADMINISTRATIVO: 'Inscribe, atiende alumnos y cobra',
  DOCENTE: 'Sus comisiones: asistencia y notas',
  PRECEPTOR: 'Asistencia y seguimiento de alumnos',
  SUBDIRECTOR: 'Casi todo, incluida la plata',
};

export function RoleToggleList({ legend, idPrefix, roles, selected, onChange }) {
  const toggle = (id, checked) =>
    onChange(roles.map((role) => role.id).filter((roleId) => (roleId === id ? checked : selected.includes(roleId))));
  return (
    <fieldset className="flex flex-col gap-2">
      <legend className="mb-1 text-size-13 font-bold text-ink">{legend}</legend>
      {roles.map((role) => (
        <DisabledReason key={role.id} reason={role.lockedReason}>
          <label htmlFor={`${idPrefix}-${role.id}`} className="flex min-h-11 w-full cursor-pointer items-center justify-between gap-3 rounded-control border border-border px-3 py-2 has-data-[state=checked]:border-primary has-data-[state=checked]:bg-accent-soft">
            <span className="flex flex-col">
              <span className="text-size-14 font-semibold text-ink">{role.label}</span>
              <span id={`${idPrefix}-${role.id}-description`} className="text-size-12 text-ink-faint">{ROLE_DESCRIPTIONS[role.id]}</span>
            </span>
            <Switch
              id={`${idPrefix}-${role.id}`}
              aria-label={role.label}
              aria-describedby={`${idPrefix}-${role.id}-description`}
              checked={selected.includes(role.id)}
              disabled={Boolean(role.lockedReason)}
              onCheckedChange={(checked) => toggle(role.id, checked)}
            />
          </label>
        </DisabledReason>
      ))}
      {selected.length > 1 && <Notice tone="accent">Usa un rol por vez. Los permisos de cada uno no se suman.</Notice>}
    </fieldset>
  );
}
