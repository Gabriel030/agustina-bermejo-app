import { Checkbox } from '@/components/ui/checkbox';
import { StatusPill } from '@/components/StatusPill';
import { moduleLabel, pluralize } from '@/features/permissions/lib/permissionGrid';

const KIND_LABELS = { VIEW: 'Consulta', CHANGE: 'Cambia datos', MONEY: 'Plata' };

function Row({ checked, disabled, onChange, children }) {
  return (
    <label className="flex min-h-11 cursor-pointer items-center gap-2.5 text-size-13 text-ink">
      <Checkbox checked={checked} disabled={disabled} onCheckedChange={(next) => onChange(next === true)} />
      {children}
    </label>
  );
}

export function ModulePermissionPicker({ modules, selected, disabled, onChange }) {
  return (
    <ul className="flex flex-col divide-y divide-border">
      {modules.map((module) => {
        const codes = module.permissions.map((permission) => permission.code);
        const granted = codes.filter((code) => selected.has(code)).length;
        const toggle = (next) => onChange(module.permissions.filter((permission) => !next || permission.kind !== 'MONEY').map((permission) => permission.code), next);
        return (
          <li key={module.module}>
            <Row checked={granted === 0 ? false : granted === codes.length ? true : 'indeterminate'} disabled={disabled} onChange={toggle}>
              <span className="flex-1 font-semibold">{moduleLabel(module.module)}</span>
              <span className="text-size-12 tabular-nums text-ink-faint">{granted} de {pluralize(codes.length, 'permiso', 'permisos')}</span>
            </Row>
          </li>
        );
      })}
    </ul>
  );
}

export function FullPermissionPicker({ modules, selected, disabled, onChange }) {
  return (
    <div className="flex flex-col gap-4">
      {modules.map((module) => (
        <fieldset key={module.module} className="flex flex-col">
          <legend className="text-size-13 font-bold text-ink-soft">{moduleLabel(module.module)}</legend>
          {module.permissions.map((permission) => (
            <Row key={permission.code} checked={selected.has(permission.code)} disabled={disabled} onChange={(next) => onChange([permission.code], next)}>
              <span className="flex-1">{permission.description}</span>
              <StatusPill tone={permission.kind === 'MONEY' || permission.sensitive ? 'warning' : 'neutral'}>{KIND_LABELS[permission.kind] ?? 'Cambia datos'}</StatusPill>
            </Row>
          ))}
        </fieldset>
      ))}
    </div>
  );
}
