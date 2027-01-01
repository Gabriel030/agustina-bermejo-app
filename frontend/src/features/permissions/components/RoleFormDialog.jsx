import { useId, useMemo, useState } from 'react';
import { describeMutationFailure } from '@/api/mutationErrorPolicy';
import { ChangesTable } from '@/components/ChangesTable';
import { DisabledReason } from '@/components/DisabledReason';
import { Notice } from '@/components/Notice';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { ReasonField } from '@/features/permissions/components/ReasonField';
import { FullPermissionPicker, ModulePermissionPicker } from '@/features/permissions/components/RolePermissionPicker';
import { useCreateRole, useUpdateRole } from '@/features/permissions/hooks/useRoles';
import { ROLE_TRAITS } from '@/features/permissions/lib/roleCatalog';
import { MIN_REASON_LENGTH, grantedByRole, pluralize } from '@/features/permissions/lib/permissionGrid';

const STEPS = [
  { key: 'data', label: 'Datos' },
  { key: 'modules', label: 'Por módulo' },
  { key: 'grid', label: 'Grilla completa' },
  { key: 'confirm', label: 'Confirmar' },
];

const LOCKED_COPY_REASON = 'Los permisos de origen se copian solo al crear el rol.';
const LOCKED_PERMISSIONS = 'Los permisos de un rol que ya existe se cambian en la grilla.';

const yesNo = (value) => (value ? 'Sí' : 'No');

function buildRows(role, form, permissionCount) {
  const fields = [
    { key: 'label', label: 'Nombre', today: role?.label, next: form.label.trim() },
    { key: 'description', label: 'Descripción', today: role ? role.description || 'Sin descripción' : undefined, next: form.description.trim() || 'Sin descripción' },
    ...ROLE_TRAITS.map((trait) => ({ key: trait.key, label: trait.label, today: role ? yesNo(role[trait.key]) : undefined, next: yesNo(form[trait.key]) })),
  ];
  if (!role) fields.push({ key: 'permissions', label: 'Permisos', next: pluralize(permissionCount, 'permiso', 'permisos') });
  return fields.map((row) => {
    const unchanged = Boolean(role) && row.today === row.next;
    return { ...row, unchanged, difference: role ? (unchanged ? 'Sin diferencia' : 'Cambia') : 'Nuevo' };
  });
}

export function RoleFormDialog({ role, roles, catalog, grid, onClose }) {
  const editing = Boolean(role);
  const fieldId = useId();
  const [step, setStep] = useState('data');
  const [form, setForm] = useState(() => ({
    label: role?.label ?? '',
    description: role?.description ?? '',
    copyFromRole: '',
    ...Object.fromEntries(ROLE_TRAITS.map((trait) => [trait.key, Boolean(role?.[trait.key])])),
  }));
  const [selected, setSelected] = useState(() => new Set(role ? grantedByRole(grid).get(role.code) : []));
  const [reason, setReason] = useState('');
  const [acknowledged, setAcknowledged] = useState(false);
  const create = useCreateRole();
  const update = useUpdateRole();
  const mutation = editing ? update : create;

  const modules = useMemo(
    () => catalog.modules
      .map((module) => ({ ...module, permissions: module.permissions.filter((permission) => !permission.fixedToDirector) }))
      .filter((module) => module.permissions.length > 0),
    [catalog],
  );
  const permissions = useMemo(() => new Map(modules.flatMap((module) => module.permissions.map((permission) => [permission.code, permission]))), [modules]);
  const chosen = [...selected].filter((code) => permissions.has(code));
  const hasSensitive = !editing && chosen.some((code) => permissions.get(code).sensitive);
  const index = STEPS.findIndex((entry) => entry.key === step);
  const change = (key, value) => setForm((current) => ({ ...current, [key]: value }));
  const rows = buildRows(role, form, chosen.length);
  const unchanged = editing && rows.every((row) => row.unchanged);

  const copyFrom = (code) => {
    const source = roles.find((entry) => entry.code === code);
    setForm((current) => ({
      ...current,
      copyFromRole: code,
      ...Object.fromEntries(ROLE_TRAITS.map((trait) => [trait.key, Boolean(source?.[trait.key])])),
    }));
    const granted = [...(grantedByRole(grid).get(code) ?? [])];
    setSelected(new Set(granted.filter((permission) => permissions.get(permission) && permissions.get(permission).kind !== 'MONEY')));
  };

  const togglePermissions = (codes, granted) =>
    setSelected((current) => {
      const next = new Set(current);
      codes.forEach((code) => (granted ? next.add(code) : next.delete(code)));
      return next;
    });

  const submit = async () => {
    const shared = {
      label: form.label.trim(),
      description: form.description.trim(),
      ...Object.fromEntries(ROLE_TRAITS.map((trait) => [trait.key, form[trait.key]])),
      reason: reason.trim(),
    };
    try {
      if (editing) await update.mutateAsync({ ...shared, code: role.code, version: role.version });
      else {
        await create.mutateAsync({
          ...shared,
          ...(form.copyFromRole && { copyFromRole: form.copyFromRole }),
          permissionCodes: chosen,
          sensitiveConfirmed: hasSensitive && acknowledged,
        });
      }
    } catch {
      return;
    }
    toast.success(editing ? `Guardamos el rol ${shared.label}.` : `Creamos el rol ${shared.label}.`);
    onClose();
  };

  const lockedNotice = editing && (
    <Notice tone="warning" role="status" className="flex flex-wrap items-center gap-2.5 text-size-13">
      <p className="flex-1">{LOCKED_PERMISSIONS}</p>
      <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={onClose}>Ir a la grilla</Button>
    </Notice>
  );

  return (
    <Dialog open onOpenChange={(open) => !open && !mutation.isPending && onClose()}>
      <DialogContent className="flex max-h-[calc(100dvh-2rem)] flex-col sm:max-w-170">
        <DialogHeader>
          <DialogTitle>{editing ? `Editar rol ${role.label}` : 'Nuevo rol'}</DialogTitle>
          <DialogDescription>Queda registrado en la auditoría con tu motivo.</DialogDescription>
        </DialogHeader>
        <Stepper pasos={STEPS} pasoActual={step} compact pasosVisitados={STEPS.slice(0, index).map((entry) => entry.key)} onStepClick={setStep} />
        <div className="flex min-h-0 flex-col gap-3.5 overflow-auto p-1">
          {step === 'data' && (
            <>
              <div className="flex flex-col gap-1.5">
                <label htmlFor={`${fieldId}-label`} className="text-size-13 font-bold text-ink">Nombre</label>
                <Input id={`${fieldId}-label`} value={form.label} maxLength={60} onChange={(event) => change('label', event.target.value)} />
              </div>
              <div className="flex flex-col gap-1.5">
                <label htmlFor={`${fieldId}-description`} className="text-size-13 font-bold text-ink">Descripción (opcional)</label>
                <Input id={`${fieldId}-description`} value={form.description} maxLength={255} onChange={(event) => change('description', event.target.value)} />
              </div>
              <div className="flex flex-col gap-1.5">
                <label htmlFor={`${fieldId}-copy`} className="text-size-13 font-bold text-ink">Copiar permisos de</label>
                <DisabledReason reason={editing ? LOCKED_COPY_REASON : null}>
                  <NativeSelect id={`${fieldId}-copy`} className="w-full" disabled={editing} value={form.copyFromRole} onChange={(event) => copyFrom(event.target.value)}>
                    <NativeSelectOption value="">Ninguno: empieza sin permisos</NativeSelectOption>
                    {roles.filter((entry) => entry.staff).map((entry) => (
                      <NativeSelectOption key={entry.code} value={entry.code}>{entry.label}</NativeSelectOption>
                    ))}
                  </NativeSelect>
                </DisabledReason>
                {!editing && <p className="text-size-12 text-ink-faint">Las acciones de plata no se copian: marcalas una por una.</p>}
              </div>
              <fieldset className="flex flex-col">
                <legend className="text-size-13 font-bold text-ink">Qué puede hacer además</legend>
                {ROLE_TRAITS.map((trait) => (
                  <label key={trait.key} className="flex min-h-11 cursor-pointer items-center gap-2.5 text-size-13 text-ink">
                    <Checkbox checked={form[trait.key]} onCheckedChange={(next) => change(trait.key, next === true)} />
                    <span>
                      {trait.label}
                      <span className="block text-size-12 text-ink-faint">{trait.hint}</span>
                    </span>
                  </label>
                ))}
              </fieldset>
            </>
          )}
          {step === 'modules' && (
            <>
              {lockedNotice}
              <ModulePermissionPicker modules={modules} selected={selected} disabled={editing} onChange={togglePermissions} />
            </>
          )}
          {step === 'grid' && (
            <>
              {lockedNotice}
              <FullPermissionPicker modules={modules} selected={selected} disabled={editing} onChange={togglePermissions} />
            </>
          )}
          {step === 'confirm' && (
            <>
              <ChangesTable rows={rows} />
              {hasSensitive && (
                <label className="flex min-h-11 cursor-pointer items-center gap-2.5 text-size-13 text-ink">
                  <Checkbox checked={acknowledged} onCheckedChange={(next) => setAcknowledged(next === true)} />
                  Entiendo que delego un permiso sensible
                </label>
              )}
              <ReasonField value={reason} onChange={setReason} />
              {mutation.error && <Notice tone="danger" role="alert">{describeMutationFailure(mutation.error)}</Notice>}
            </>
          )}
        </div>
        <DialogFooter>
          <Button type="button" variant="outline" className="min-h-11 md:min-h-8" disabled={mutation.isPending} onClick={index === 0 ? onClose : () => setStep(STEPS[index - 1].key)}>
            {index === 0 ? 'Cancelar' : 'Volver'}
          </Button>
          {step === 'confirm' ? (
            <Button
              type="button"
              variant="primary"
              className="min-h-11 md:min-h-8"
              loading={mutation.isPending}
              disabled={unchanged || reason.trim().length < MIN_REASON_LENGTH || (hasSensitive && !acknowledged)}
              onClick={submit}
            >
              {editing ? 'Guardar cambios' : 'Crear rol'}
            </Button>
          ) : (
            <Button type="button" variant="primary" className="min-h-11 md:min-h-8" disabled={!form.label.trim()} onClick={() => setStep(STEPS[index + 1].key)}>
              Siguiente
            </Button>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
