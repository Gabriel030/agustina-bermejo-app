import { useState } from 'react';
import { ChevronDown, ChevronRight } from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { describeError } from '@/api/describeError';
import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { StickyActionBar } from '@/components/StickyActionBar';
import { DisabledReason } from '@/components/DisabledReason';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { ChangeStaffRoleDialog, DIRECTOR_ROLE, moduleLabel, roleLabel, usePermissionCatalog, usePermissionGridData } from '@/features/permissions';
import { useLegajoPersonal } from '@/features/identity/hooks/useLegajoPersonal';
import { canManageStaffRoles } from '@/features/identity/staffRoles';
import { usePersonPermissions, useSavePersonPermissions } from '@/features/identity/hooks/usePersonPermissions';
import { withMenuPermissions } from '@/features/identity/lib/menuPermissionSync';
import { PersonPermissionsReviewDialog } from '@/features/identity/components/PersonPermissionsReviewDialog';

const FIXED_CODES = new Set([
  'identity.manage_roles',
  'identity.assign_roles',
  'identity.manage_permission_grid',
  'identity.manage_person_permissions',
]);
const FILTERS = [
  { value: 'all', label: 'Todos' },
  { value: 'granted', label: 'Con acceso' },
  { value: 'custom', label: 'Personalizados' },
];
const formatDate = (value) => value.slice(0, 10).split('-').reverse().join('/');

function buildModules(catalog, items) {
  const byCode = new Map(items.map((item) => [item.code, item]));
  return catalog.modules.map(({ module, permissions }) => ({
    module,
    permissions: permissions.map((permission) => {
      const item = byCode.get(permission.code);
      const source = item?.source ?? null;
      const granted = Boolean(item) && source !== 'REDUCED';
      const inRole = source === 'ROLE' || source === 'REDUCED';
      return { ...permission, module, source, granted, inRole, extension: item?.extension ?? null };
    }),
  }));
}

function toChange(permission) {
  const next = !permission.granted;
  const addsExtension = !permission.extension;
  const money = addsExtension && next && permission.module === 'billing';
  return {
    code: permission.code,
    label: permission.description,
    next,
    money,
    needsConfirmation: permission.sensitive || money || (addsExtension && next && permission.code.endsWith('_all')),
    extensionId: permission.extension?.id,
  };
}

function toOperation(change, { expiresAt, sensitiveConfirmed }) {
  if (change.extensionId) return { type: 'revoke', extensionId: change.extensionId };
  return {
    type: 'grant',
    permission: change.code,
    effect: change.next ? 'ADDED' : 'REDUCED',
    expiresAt: change.money ? expiresAt : undefined,
    sensitiveConfirmed: Boolean(change.needsConfirmation && sensitiveConfirmed),
  };
}

function blockedReasonFor(permission, { tabReason, inactive, myCodes }) {
  if (tabReason) return tabReason;
  if (permission.directorIrrevocable || FIXED_CODES.has(permission.code) || (!permission.granted && permission.fixedToDirector)) {
    return 'Es un permiso fijo: no admite cambios por persona.';
  }
  if (permission.extension) return null;
  if (inactive) return 'La persona está dada de baja. Reactivala en la pestaña Datos.';
  if (!permission.granted && myCodes && !myCodes.has(permission.code)) {
    return 'Tu rol no tiene este permiso. Solo puede otorgarlo quien lo tenga.';
  }
  return null;
}

function GrantedBy({ personId }) {
  const { data } = useLegajoPersonal(personId);
  const name = data ? `${data.nombre} ${data.apellido}` : 'un ADMIN';
  return <span className="text-size-12 text-ink-faint">Otorgado por {name}</span>;
}

function EditRolesDialog({ person, onClose }) {
  const grid = usePermissionGridData();
  if (grid.isLoading) return null;
  return <ChangeStaffRoleDialog person={person} grid={grid.data ?? { roles: [] }} onClose={onClose} />;
}

function EditRoles({ person }) {
  const { usuario } = useAuth();
  const { permissionCodes } = useMyPermissions();
  const [open, setOpen] = useState(false);

  let reason = null;
  if (person.roles.includes(DIRECTOR_ROLE)) reason = 'El rol del ADMIN no se puede cambiar.';
  else if (!permissionCodes?.has('identity.change_staff_role') || !canManageStaffRoles(usuario?.roles, person.roles)) {
    reason = 'No podés cambiar estos roles. Pedíselo al ADMIN.';
  } else if (person.status !== 'ACTIVE') reason = 'La persona está dada de baja. Reactivala primero.';

  return (
    <>
      <DisabledReason reason={reason}>
        <Button type="button" variant="outline" className="min-h-11 md:min-h-8" disabled={Boolean(reason)} onClick={() => setOpen(true)}>
          Editar roles
        </Button>
      </DisabledReason>
      {open && <EditRolesDialog person={person} onClose={() => setOpen(false)} />}
    </>
  );
}

function InactiveNotice({ person, onShowData }) {
  const { usuario } = useAuth();
  const { permissionCodes } = useMyPermissions();
  const canReactivate = permissionCodes?.has('identity.reactivate_staff') && canManageStaffRoles(usuario?.roles, person.roles);
  return (
    <Notice tone="warning" className="flex flex-wrap items-center justify-between gap-3">
      <span>La persona está dada de baja: no se le pueden sumar ni quitar permisos.{canReactivate ? '' : ' La puede reactivar el ADMIN.'}</span>
      {canReactivate && (
        <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={onShowData}>
          Ir a reactivar
        </Button>
      )}
    </Notice>
  );
}

function PermissionRow({ permission, checked, changed, reason, onToggle }) {
  const added = checked && !permission.inRole;
  const removed = !checked && permission.inRole;
  return (
    <li className="flex min-h-11 items-center justify-between gap-3 border-t border-border py-2">
      <div className="flex flex-wrap items-center gap-2 text-size-14 text-ink">
        <span>{permission.description}</span>
        {added && <StatusPill tone="success">Agregado</StatusPill>}
        {removed && <StatusPill tone="warning">Quitado</StatusPill>}
        {changed && <StatusPill tone="neutral">Sin guardar</StatusPill>}
        {permission.extension?.expiresAt && (
          <span className="text-size-12 text-ink-faint">Vence {formatDate(permission.extension.expiresAt)}</span>
        )}
        {permission.extension?.grantedBy && <GrantedBy personId={String(permission.extension.grantedBy)} />}
        {permission.extension && <InfoTip label={`Motivo de ${permission.description}`}>{permission.extension.reason}</InfoTip>}
      </div>
      <DisabledReason reason={reason}>
        <Switch aria-label={permission.description} checked={checked} disabled={Boolean(reason)} onCheckedChange={onToggle} />
      </DisabledReason>
    </li>
  );
}

function ModuleSection({ module, open, onOpen, draft, context, onToggle }) {
  const checked = (permission) => permission.granted !== draft.has(permission.code);
  const on = module.permissions.filter(checked).length;
  const added = module.permissions.filter((permission) => checked(permission) && !permission.inRole).length;
  const removed = module.permissions.filter((permission) => !checked(permission) && permission.inRole).length;
  const Chevron = open ? ChevronDown : ChevronRight;
  return (
    <div className="border-t border-border first:border-t-0">
      <Button
        type="button"
        variant="ghost"
        aria-expanded={open}
        onClick={onOpen}
        className="flex h-auto min-h-11 w-full items-center justify-between gap-3 px-0 py-2 text-left"
      >
        <b className="text-size-14 text-ink">{moduleLabel(module.module)}</b>
        <span className="flex items-center gap-2 text-size-13 text-ink-soft">
          {added > 0 && <StatusPill tone="success">+{added}</StatusPill>}
          {removed > 0 && <StatusPill tone="warning">−{removed}</StatusPill>}
          {on ? `${on} de ${module.permissions.length}` : 'Sin acceso'}
          <Chevron className="size-4" aria-hidden="true" />
        </span>
      </Button>
      {open && (
        <ul className="pb-2 pl-4">
          {module.permissions.map((permission) => (
            <PermissionRow
              key={permission.code}
              permission={permission}
              checked={checked(permission)}
              changed={draft.has(permission.code)}
              reason={blockedReasonFor(permission, context)}
              onToggle={() => onToggle(permission.code)}
            />
          ))}
        </ul>
      )}
    </div>
  );
}

function RolePermissions({ personId, role, context, canManage }) {
  const catalog = usePermissionCatalog();
  const person = usePersonPermissions(personId, role);
  const save = useSavePersonPermissions(personId, role);
  const [draft, setDraft] = useState(() => new Set());
  const [filter, setFilter] = useState('all');
  const [openModule, setOpenModule] = useState(null);
  const [review, setReview] = useState(null);

  if (catalog.isError || person.isError) {
    const failed = person.isError ? person : catalog;
    return <LoadErrorState error={failed.error} onRetry={failed.refetch} resource="los permisos" />;
  }
  if (!catalog.data || !person.data) return <Skeleton className="h-40 w-full" />;

  const modules = buildModules(catalog.data, person.data.permissions);
  const all = modules.flatMap((module) => module.permissions);
  const extensions = all.filter((permission) => permission.extension);
  const addedCount = extensions.filter((permission) => permission.source === 'ADDED').length;
  const visible = modules
    .map((module) => ({
      ...module,
      shown: filter === 'all'
        || module.permissions.some((permission) => (filter === 'granted' ? permission.granted : permission.extension)),
    }))
    .filter((module) => module.shown);
  const restoreChanges = extensions.map((permission) => ({
    ...toChange(permission),
    next: permission.source === 'REDUCED',
    needsConfirmation: permission.sensitive,
  }));

  const pending = withMenuPermissions({ role, permissions: all, draft, actorCodes: context.myCodes });
  const pendingChanges = all.filter((permission) => pending.has(permission.code)).map(toChange);

  const toggle = (code) => {
    const next = new Set(draft);
    if (!next.delete(code)) next.add(code);
    setDraft(next);
  };

  const confirm = (values) => {
    const restore = review === 'restore';
    save.mutate(
      {
        restore,
        reason: values.reason,
        sensitiveConfirmed: Boolean(values.sensitiveConfirmed),
        operations: restore ? [] : pendingChanges.map((change) => toOperation(change, values)),
      },
      {
        onSuccess: () => toast.success('Permisos actualizados'),
        onError: (error) => toast.error(describeError(error, { fallback: 'No se pudieron guardar los permisos.' })),
        onSettled: () => {
          setDraft(new Set());
          setReview(null);
        },
      },
    );
  };

  const restoreReason = context.tabReason;

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <ToggleGroup type="single" variant="outline" value={filter} onValueChange={(value) => value && setFilter(value)} aria-label="Filtrar permisos">
          {FILTERS.map((option) => (
            <ToggleGroupItem key={option.value} value={option.value}>{option.label}</ToggleGroupItem>
          ))}
        </ToggleGroup>
        <span className="text-size-13 text-ink-soft">
          {addedCount} ampliados · {extensions.length - addedCount} reducidos
        </span>
        {extensions.length > 0 && (
          <DisabledReason reason={restoreReason}>
            <Button type="button" variant="outline" size="sm" disabled={Boolean(restoreReason)} onClick={() => setReview('restore')}>
              Volver a lo del rol
            </Button>
          </DisabledReason>
        )}
      </div>
      <Card className="px-5 py-1">
        {visible.length === 0 ? (
          <EmptyState
            title="Usa exactamente los permisos de su rol"
            action={<Button type="button" variant="outline" onClick={() => setFilter('all')}>Ver todos los permisos</Button>}
          />
        ) : (
          visible.map((module) => (
            <ModuleSection
              key={module.module}
              module={module}
              open={openModule === module.module}
              onOpen={() => setOpenModule(openModule === module.module ? null : module.module)}
              draft={draft}
              context={context}
              onToggle={toggle}
            />
          ))
        )}
      </Card>
      {canManage && draft.size > 0 && (
        <StickyActionBar summary={`${draft.size} ${draft.size === 1 ? 'cambio' : 'cambios'} por aplicar`} aria-label="Cambios por aplicar">
          <Button type="button" variant="outline" className="min-h-11" onClick={() => setDraft(new Set())}>
            Descartar
          </Button>
          <Button type="button" variant="primary" className="min-h-11" onClick={() => setReview('draft')}>
            Revisar cambios
          </Button>
        </StickyActionBar>
      )}
      {review && (
        <PersonPermissionsReviewDialog
          changes={review === 'restore' ? restoreChanges : pendingChanges}
          isPending={save.isPending}
          onCancel={() => setReview(null)}
          onConfirm={confirm}
        />
      )}
    </div>
  );
}

export function PersonPermissionsTab({ person, onShowData }) {
  const { roles, status } = person;
  const personId = String(person.id);
  const { usuario } = useAuth();
  const { permissionCodes, isLoading } = useMyPermissions();
  const [selected, setSelected] = useState(roles[0]);
  const role = roles.includes(selected) ? selected : roles[0];
  const canManage = Boolean(permissionCodes?.has('identity.manage_person_permissions'));

  let tabReason = null;
  if (!canManage) tabReason = 'Solo el ADMIN puede cambiar los permisos de una persona.';
  else if (String(usuario?.id) === String(personId)) tabReason = 'No podés cambiar tus propios permisos. Pedíselo a otro ADMIN.';
  else if (role === DIRECTOR_ROLE) tabReason = 'El rol ADMIN no admite cambios por persona.';

  if (isLoading) return <Skeleton className="h-40 w-full" />;

  const context = { tabReason, inactive: status !== 'ACTIVE', myCodes: permissionCodes };

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
      {roles.length > 1 ? (
        <div className="flex flex-wrap items-center gap-2">
          <b className="text-size-14 text-ink">Permisos como</b>
          <ToggleGroup type="single" variant="outline" value={role} onValueChange={(value) => value && setSelected(value)} aria-label="Permisos como">
            {roles.map((option) => (
              <ToggleGroupItem key={option} value={option}>{roleLabel(option)}</ToggleGroupItem>
            ))}
          </ToggleGroup>
          <InfoTip label="Varios roles">Usa un rol por vez. Los permisos de cada uno no se suman.</InfoTip>
        </div>
      ) : (
        <b className="text-size-14 text-ink">{roleLabel(role)}</b>
      )}
      <EditRoles person={person} />
      </div>
      {tabReason && <Notice>{tabReason}</Notice>}
      {status !== 'ACTIVE' && !tabReason && <InactiveNotice person={person} onShowData={onShowData} />}
      <RolePermissions key={role} personId={personId} role={role} context={context} canManage={canManage} />
    </div>
  );
}
