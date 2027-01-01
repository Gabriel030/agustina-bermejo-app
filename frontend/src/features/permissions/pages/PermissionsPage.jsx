import { useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Lock, Plus, SearchX, FolderOpen } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { describeMutationFailure } from '@/api/mutationErrorPolicy';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { cn } from '@/lib/utils';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { TooltipProvider } from '@/components/ui/tooltip';
import { ChangeStaffRoleDialog } from '@/features/permissions/components/ChangeStaffRoleDialog';
import { AffectedPeopleNotice } from '@/features/permissions/components/AffectedPeopleNotice';
import { PermissionsByPersonTab } from '@/features/permissions/components/PermissionsByPersonTab';
import { PersonFilterBanner } from '@/features/permissions/components/PersonFilterBanner';
import { PendingChangesBar } from '@/features/permissions/components/PendingChangesBar';
import { GRID_COLUMNS, PermissionModuleSection } from '@/features/permissions/components/PermissionModuleSection';
import { RolePermissionFilter } from '@/features/permissions/components/RolePermissionFilter';
import { PermissionToolbar } from '@/features/permissions/components/PermissionToolbar';
import { ReviewChangesDialog } from '@/features/permissions/components/ReviewChangesDialog';
import { usePermissionCatalog, usePermissionGridData } from '@/features/permissions/hooks/usePermissionGrid';
import { usePermissionDraft } from '@/features/permissions/hooks/usePermissionDraft';
import { useStaffDirectory, useStaffPerson } from '@/features/permissions/hooks/useStaffDirectory';
import { useSavePermissionChanges } from '@/features/permissions/hooks/useSavePermissionChanges';
import { peopleByRole } from '@/features/permissions/lib/roleChange';
import { GRID_FORBIDDEN_CODE, countExtensionsMadeRedundant, describeChangeCount, grantedByRole, matchesRoleFilters, permissionMatches } from '@/features/permissions/lib/permissionGrid';
import { RemoveRoleDialog } from '@/features/permissions/components/RemoveRoleDialog';
import { RestoreRoleBaseDialog } from '@/features/permissions/components/RestoreRoleBaseDialog';
import { RoleDifferenceCount, RoleExtendedPeopleCount, RoleMenu } from '@/features/permissions/components/RoleColumnControls';
import { RoleFormDialog } from '@/features/permissions/components/RoleFormDialog';
import { useRoles } from '@/features/permissions/hooks/useRoles';
import { MANAGE_ROLES_PERMISSION, RoleLabelContext, differencesByRole, gridColumns, labelResolver } from '@/features/permissions/lib/roleCatalog';
import { useCan } from '@/hooks/useCan';
import { useMediaQuery } from '@/hooks/useMediaQuery';

const PAGE_TITLE = 'Roles y permisos';
const PAGE_DESCRIPTION = 'Definí qué puede hacer cada rol en cada módulo. Cada cambio pide un motivo y queda en el registro de auditoría.';
const PAGE_DESCRIPTION_READ_ONLY = 'Mirá qué puede hacer cada rol en cada módulo.';

function PermissionsSkeleton() {
  return (
    <Card className="p-0" role="status" aria-busy="true" aria-label="Cargando permisos">
      {Array.from({ length: 6 }, (_, index) => (
        <div key={index} className="flex items-center gap-3.5 border-b border-border p-4 last:border-b-0">
          <Skeleton className="h-4 w-4" />
          <div className="flex flex-1 flex-col gap-2">
            <Skeleton className={index % 2 ? "h-3.5 w-2/5" : "h-3.5 w-1/3"} />
            <Skeleton className="h-2.5 w-1/5" />
          </div>
          <Skeleton className="h-4 w-15" />
          <Skeleton className="h-4 w-15" />
        </div>
      ))}
    </Card>
  );
}

function PermissionsGrid({ catalog, grid, catalogRoles }) {
  const [query, setQuery] = useState('');
  const [moduleFilter, setModuleFilter] = useState('');
  const [roleFilters, setRoleFilters] = useState({});
  const [openModules, setOpenModules] = useState(() => new Set());
  const [reviewing, setReviewing] = useState(false);
  const [saveError, setSaveError] = useState(null);
  const [tab, setTab] = useState('grid');
  const [roleChangeTarget, setRoleChangeTarget] = useState(null);
  const [searchParams, setSearchParams] = useSearchParams();
  const personId = searchParams.get('persona');
  const editable = grid.editable !== false;
  const canManageRoles = useCan(MANAGE_ROLES_PERMISSION) && editable;
  const compact = useMediaQuery('(max-width: 767px)');
  const [roleDialog, setRoleDialog] = useState(null);
  const personQuery = useStaffPerson(editable ? personId : null);
  const person = editable && personId ? personQuery.data : null;
  const staffQuery = useStaffDirectory({ enabled: editable });
  const staffByRole = useMemo(() => peopleByRole(staffQuery.data), [staffQuery.data]);
  const draft = usePermissionDraft(grid);
  const save = useSavePermissionChanges();

  const catalogIndex = useMemo(() => new Map(catalog.modules.flatMap((module) => module.permissions.map((permission) => [permission.code, { ...permission, module: module.module }]))), [catalog]);
  const total = catalogIndex.size;
  const searching = query.trim() !== '';
  const roles = useMemo(() => gridColumns(grid, catalogRoles), [grid, catalogRoles]);
  const differences = useMemo(() => differencesByRole(grid), [grid]);
  const labelOf = useMemo(() => labelResolver(catalogRoles), [catalogRoles]);
  const closeRoleDialog = () => setRoleDialog(null);
  const roleActions = canManageRoles && {
    onEdit: (role) => setRoleDialog({ type: 'edit', role }),
    onRestore: (role) => setRoleDialog({ type: 'restore', role }),
    onRemove: (role) => setRoleDialog({ type: 'remove', role }),
  };
  const savedGrants = useMemo(() => grantedByRole(grid), [grid]);
  const changeRoleFilter = (roleId, selected) => setRoleFilters((current) => ({ ...current, [roleId]: selected }));

  const viewPermissionsOf = (target) => {
    setSearchParams({ persona: String(target.id) });
    setTab('grid');
  };
  const clearPersonFilter = () => setSearchParams({});
  const changedPersonRoles = person ? person.roles.filter((role) => draft.changes.some((change) => change.role === role)) : [];

  const visibleModules = catalog.modules
    .filter((module) => !moduleFilter || module.module === moduleFilter)
    .map((module) => ({ module, permissions: module.permissions.filter((permission) => permissionMatches(module, permission, query) && matchesRoleFilters(permission, roleFilters, savedGrants)) }))
    .filter((entry) => entry.permissions.length > 0);
  const shown = visibleModules.reduce((sum, entry) => sum + entry.permissions.length, 0);
  const allOpen = openModules.size >= catalog.modules.length;
  const moduleCount = new Set(draft.changes.map((change) => catalogIndex.get(change.permissionCode)?.module)).size;

  const toggleOpen = (module) =>
    setOpenModules((current) => {
      const next = new Set(current);
      if (next.has(module)) next.delete(module);
      else next.add(module);
      return next;
    });
  const clearFilters = () => {
    setQuery('');
    setModuleFilter('');
    setRoleFilters({});
  };

  const closeReview = () => {
    setReviewing(false);
    setSaveError(null);
  };

  const confirmSave = async (reason, sensitiveConfirmed) => {
    const count = draft.changes.length;
    let savedCount = 0;
    setSaveError(null);
    try {
      await save.mutateAsync({
        reason,
        changes: draft.changes,
        sensitiveConfirmed,
        isSensitive: (change) => Boolean(catalogIndex.get(change.permissionCode)?.sensitive),
        onChunkSaved: (chunk) => {
          savedCount += chunk.length;
          draft.settle(chunk);
        },
      });
      closeReview();
      toast.success(`Guardamos ${describeChangeCount(count)}. Quedaron en la auditoría.`);
    } catch (error) {
      setSaveError(
        error?.code === GRID_FORBIDDEN_CODE
          ? { title: 'No se guardó nada.', message: 'No tenés permiso para cambiar la grilla. Solo el ADMIN puede editarla; si creés que es un error, pedíselo a él.' }
          : {
              title: 'No pudimos guardar todo.',
              message:
                savedCount > 0
                  ? `Se guardaron ${describeChangeCount(savedCount)}; quedan ${count - savedCount}. ${describeMutationFailure(error)}`
                  : describeMutationFailure(error),
            },
      );
    }
  };

  const gridContent = (
    <>
      {!editable && (
        <Notice tone="warning" role="status" className="flex items-start gap-2.5 px-3.5 py-3 text-size-13">
          <Lock className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
          <p>
            <b>Estás viendo la grilla en modo lectura.</b> Solo el ADMIN puede modificar los permisos. El Subdirector y el resto de los roles pueden verlos, no cambiarlos. Si necesitás un cambio, pedíselo al ADMIN.
          </p>
        </Notice>
      )}
      {person && <PersonFilterBanner person={person} editable={editable} onChangeRole={setRoleChangeTarget} onClearFilter={clearPersonFilter} />}
      {changedPersonRoles.map((role) => (
        <AffectedPeopleNotice key={role} roleId={role} people={staffByRole.get(role) ?? []} />
      ))}
      {canManageRoles && (
        <div className="flex justify-end">
          <Button type="button" variant="primary" className="min-h-11 md:min-h-8" onClick={() => setRoleDialog({ type: 'create' })}>
            <Plus className="size-4" aria-hidden="true" />
            Nuevo rol
          </Button>
        </div>
      )}
      {compact && (
        <ul className="flex flex-col divide-y divide-border rounded-card border border-border px-3" aria-label="Roles">
          {roles.map((role) => (
            <li key={role.id} className="flex min-h-11 items-center gap-2 text-size-13 font-semibold text-ink">
              <span className="flex-1">{role.label}</span>
              <RoleDifferenceCount role={role} />
              <RoleExtendedPeopleCount role={role} />
              {roleActions && <RoleMenu role={role} {...roleActions} />}
            </li>
          ))}
        </ul>
      )}
      <PermissionToolbar
        modules={catalog.modules}
        query={query}
        onQueryChange={setQuery}
        moduleFilter={moduleFilter}
        onModuleFilterChange={setModuleFilter}
        allOpen={allOpen}
        onToggleAll={() => setOpenModules(allOpen ? new Set() : new Set(catalog.modules.map((module) => module.module)))}
        shown={shown}
        total={total}
        roles={roles}
        roleFilters={roleFilters}
        onRoleFilterChange={changeRoleFilter}
      />
      <Card className={cn('overflow-clip p-0', roles.length > 6 && 'overflow-x-auto')} style={{ '--role-count': roles.length }} role="region" aria-label="Permisos por módulo y rol">
        <div className={`hidden border-b border-border bg-table-head text-size-12 font-bold text-ink-soft ${GRID_COLUMNS}`}>
          <div className="px-4 py-2.5">Módulo y permiso</div>
          {roles.map((role) => (
            <div key={role.id} className={cn('px-2 py-2.5 text-center', person?.roles.includes(role.id) && 'bg-accent-soft text-ink')}>
              <span className="flex flex-col items-center gap-0.5">
                {role.label}
                <RolePermissionFilter role={role} selected={roleFilters[role.id]} onChange={(value) => changeRoleFilter(role.id, value)} />
                {!compact && <RoleDifferenceCount role={role} />}
                {!compact && <RoleExtendedPeopleCount role={role} />}
                {!compact && roleActions && <RoleMenu role={role} {...roleActions} />}
              </span>
              {person?.roles.includes(role.id) && <StatusPill tone="accent" className="mt-1 block">Su rol</StatusPill>}
            </div>
          ))}
        </div>
        {visibleModules.length ? (
          visibleModules.map(({ module, permissions }) => (
            <PermissionModuleSection
              key={module.module}
              module={module}
              roles={roles}
              permissions={permissions}
              open={searching || openModules.has(module.module)}
              editable={editable}
              onToggleOpen={() => toggleOpen(module.module)}
              draft={draft}
              personRoles={person?.roles}
              differences={differences}
            />
          ))
        ) : (
          <EmptyState
            icon={<SearchX className="mx-auto size-6 text-ink-faint" aria-hidden="true" />}
            title="No hay permisos que coincidan"
            description="Probá con otra palabra o quitá los filtros de módulo o de rol."
            action={
              <Button className="min-h-11 md:min-h-8" type="button" variant="outline" onClick={clearFilters}>
                Limpiar filtros
              </Button>
            }
            className="py-12"
          />
        )}
      </Card>
    </>
  );

  return (
    <RoleLabelContext.Provider value={labelOf}>
      <TooltipProvider>
      {editable ? (
        <Tabs value={tab} onValueChange={setTab} className="gap-4">
          <TabsList variant="line">
            <TabsTrigger value="grid">Por rol</TabsTrigger>
            <TabsTrigger value="person">Por persona</TabsTrigger>
          </TabsList>
          <TabsContent value="grid" forceMount className="flex flex-col gap-4 data-[state=inactive]:hidden">
            {gridContent}
          </TabsContent>
          <TabsContent value="person">
            <PermissionsByPersonTab editable={editable} onChangeRole={setRoleChangeTarget} onViewPermissions={viewPermissionsOf} />
          </TabsContent>
        </Tabs>
      ) : (
        <div className="flex flex-col gap-4">{gridContent}</div>
      )}
      </TooltipProvider>
      {editable && draft.changes.length > 0 && (
        <PendingChangesBar changeCount={draft.changes.length} moduleCount={moduleCount} onDiscard={draft.discard} onReview={() => setReviewing(true)} />
      )}
      {editable && reviewing && draft.changes.length > 0 && (
        <ReviewChangesDialog
          open
          onClose={closeReview}
          changes={draft.changes}
          catalogIndex={catalogIndex}
          peopleByRole={staffByRole}
          redundantExtensionCount={countExtensionsMadeRedundant(grid, draft.changes)}
          saving={save.isPending}
          error={saveError}
          onConfirm={confirmSave}
        />
      )}
      {editable && roleChangeTarget && <ChangeStaffRoleDialog person={roleChangeTarget} grid={grid} onClose={() => setRoleChangeTarget(null)} />}
      {canManageRoles && (roleDialog?.type === 'create' || roleDialog?.type === 'edit') && (
        <RoleFormDialog role={roleDialog.role} roles={roles} catalog={catalog} grid={grid} onClose={closeRoleDialog} />
      )}
      {canManageRoles && roleDialog?.type === 'remove' && (
        <RemoveRoleDialog
          role={roleDialog.role}
          onClose={closeRoleDialog}
          onViewPeople={() => {
            closeRoleDialog();
            setTab('person');
          }}
        />
      )}
      {canManageRoles && roleDialog?.type === 'restore' && (
        <RestoreRoleBaseDialog role={roleDialog.role} differences={differences.get(roleDialog.role.id)} catalogIndex={catalogIndex} onClose={closeRoleDialog} />
      )}
    </RoleLabelContext.Provider>
  );
}

export function PermissionsPage() {
  const catalogQuery = usePermissionCatalog();
  const gridQuery = usePermissionGridData();
  const rolesQuery = useRoles();
  const error = catalogQuery.error ?? gridQuery.error ?? rolesQuery.error;
  const loading = catalogQuery.isLoading || gridQuery.isLoading || rolesQuery.isLoading;

  let body;
  if (error?.status === 403) {
    body = (
      <Card className="flex flex-1 flex-col p-12" role="alert">
        <EmptyState
          icon={<Lock className="mx-auto size-6 text-ink-soft" aria-hidden="true" />}
          title="No tenés acceso a esta pantalla"
          description="Esta pantalla es para el ADMIN, y el Subdirector puede verla sin editarla. Si creés que es un error, pedíselo a quien administra tu institución."
          action={
            <Button asChild variant="outline">
              <Link to="/">Volver al inicio</Link>
            </Button>
          }
        />
      </Card>
    );
  } else if (loading) {
    body = <PermissionsSkeleton />;
  } else if (error) {
    body = (
      <LoadErrorState
        error={error}
        resource="los permisos"
        onRetry={() => {
          catalogQuery.refetch();
          gridQuery.refetch();
          rolesQuery.refetch();
        }}
      />
    );
  } else if (!catalogQuery.data.modules.length) {
    body = (
      <Card className="flex flex-1 flex-col p-12">
        <EmptyState icon={FolderOpen} title="Todavía no hay permisos cargados" description="El catálogo de permisos está vacío. Cuando el sistema lo cargue, vas a poder asignar permisos a cada rol desde esta pantalla, en la pestaña «Por rol»." />
      </Card>
    );
  } else {
    body = <PermissionsGrid catalog={catalogQuery.data} grid={gridQuery.data} catalogRoles={rolesQuery.data} />;
  }

  return (
    <PageContainer title={PAGE_TITLE} description={gridQuery.data?.editable === false ? PAGE_DESCRIPTION_READ_ONLY : PAGE_DESCRIPTION} className="pb-28">
      {body}
    </PageContainer>
  );
}
