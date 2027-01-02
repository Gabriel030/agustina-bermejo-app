import { useState } from 'react';
import { AlertTriangle, ChevronRight, LogOut } from 'lucide-react';
import { Link } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { describeMutationFailure } from '@/api/mutationErrorPolicy';
import { ChangesTable } from '@/components/ChangesTable';
import { EmptyState } from '@/components/EmptyState';
import { RoleToggleList } from '@/components/RoleToggleList';
import { Skeleton } from '@/components/Skeleton';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Textarea } from '@/components/ui/textarea';
import { useAuth } from '@/context/AuthContext';
import { manageableStaffRoles } from '@/features/identity';
import { useChangeStaffRole } from '@/features/permissions/hooks/useChangeStaffRole';
import { useRoleChangeImpact } from '@/features/permissions/hooks/useRoleChangeImpact';
import { MAX_REASON_LENGTH, MIN_REASON_LENGTH } from '@/features/permissions/lib/permissionGrid';
import { ROLE_CHANGE_STEPS, TEACHING_KIND_LABELS, buildRoleChangeRows, entryRole, sameRoleSet, staffFullName, staffRolesLabel } from '@/features/permissions/lib/roleChange';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { cn } from '@/lib/utils';
import { Notice } from '@/components/Notice';
import { useRoles } from '@/features/permissions/hooks/useRoles';
import { DIRECTOR_ROLE, assignableRoles, useRoleLabel } from '@/features/permissions/lib/roleCatalog';

const ACTION_BUTTON = 'min-h-11 md:min-h-8';
const REASON_ID = 'staff-role-change-reason';
const REASON_HINT_ID = `${REASON_ID}-hint`;
const REASON_ERROR_ID = `${REASON_ID}-error`;

const ASSIGNMENT_RESOLUTIONS = {
  COMMISSION: { path: '/oferta-academica', permission: 'academicstructure.manage_offering_cycle', action: 'Ir a Oferta académica' },
  OPEN_CLOSURE_REPORT: { path: '/cierres-de-comision', permission: 'evaluation.read_commission_closures', action: 'Ir a Cierres de comisión' },
  EXAM_BOARD: { path: '/mesas-de-examen', permission: 'evaluation.read_exam_boards', action: 'Ir a Mesas de examen' },
};

function AssignmentResolutions({ assignments }) {
  const { permissionCodes } = useMyPermissions();
  const resolutions = [...new Set(assignments.map((assignment) => assignment.kind))].map((kind) => ASSIGNMENT_RESOLUTIONS[kind]).filter(Boolean);
  const allowed = resolutions.filter((resolution) => permissionCodes?.has(resolution.permission));
  return (
    <div className="mt-1.5 flex flex-wrap items-center gap-3">
      {allowed.map((resolution) => (
        <Link key={resolution.path} to={resolution.path} className="inline-flex min-h-11 items-center font-semibold underline md:min-h-8">
          {resolution.action}
        </Link>
      ))}
      {allowed.length < resolutions.length && <span>Lo demás lo puede reasignar el ADMIN.</span>}
    </div>
  );
}

function PermissionDiffList({ title, permissions, tone }) {
  if (permissions.length === 0) return null;
  return (
    <Collapsible>
      <CollapsibleTrigger className="group flex min-h-11 w-full items-center gap-1.5 text-left text-size-13 font-semibold text-ink md:min-h-8">
        <ChevronRight className="size-4 shrink-0 text-ink-faint transition-transform group-data-[state=open]:rotate-90 motion-reduce:transition-none" aria-hidden="true" />
        <span className={tone === 'gain' ? 'text-success-ink' : 'text-danger-ink'}>{title}</span>
      </CollapsibleTrigger>
      <CollapsibleContent>
        <ul className="flex flex-col gap-1 pl-5 text-size-13 text-ink-soft">
          {permissions.map((permission) => (
            <li key={permission.code}>
              {permission.description} <code className="text-size-12 text-ink-faint">{permission.code}</code>
            </li>
          ))}
        </ul>
      </CollapsibleContent>
    </Collapsible>
  );
}

function ConfirmStep({ person, toRoles, entryFrom, entryTo, grid, impactQuery, entryImpactQuery, reason, onReasonChange, reasonTouched, onReasonBlur, serverError }) {
  const labelOf = useRoleLabel();
  const impact = impactQuery.data;
  const entryImpact = entryImpactQuery.data;
  const queries = [impactQuery, entryImpactQuery];
  const failedQuery = queries.find((query) => query.isError);
  const reasonTooShort = reason.trim().length < MIN_REASON_LENGTH;
  const showReasonError = reasonTouched && reasonTooShort;

  if (queries.some((query) => query.isLoading)) {
    return (
      <div className="flex flex-col gap-2" role="status" aria-busy="true" aria-label="Calculando el impacto del cambio">
        <Skeleton className="h-16 w-full" />
        <Skeleton className="h-10 w-full" />
      </div>
    );
  }
  if (failedQuery) {
    return (
      <EmptyState
        icon={<AlertTriangle className="mx-auto size-6 text-warning-ink" aria-hidden="true" />}
        title="No pudimos calcular el impacto"
        description={describeError(failedQuery.error).message}
        action={
          <Button type="button" variant="outline" className={ACTION_BUTTON} onClick={() => failedQuery.refetch()}>
            Reintentar
          </Button>
        }
      />
    );
  }

  return (
    <div className="flex flex-col gap-4">
      <ChangesTable rows={buildRoleChangeRows({ fromRoles: person.roles, toRoles, entryFrom, entryTo, impact: entryImpact, grid, labelOf })} />
      {(person.roles.length > 1 || toRoles.length > 1) && (
        <p className="text-size-12 text-ink-faint">Los permisos comparan el rol con el que ingresa por defecto. Si elige otro de sus roles, ve solo los permisos de ese rol.</p>
      )}
      <div className="flex flex-col">
        <PermissionDiffList tone="gain" title={`Gana ${entryImpact.gainedPermissions.length} ${entryImpact.gainedPermissions.length === 1 ? 'permiso' : 'permisos'}`} permissions={entryImpact.gainedPermissions} />
        <PermissionDiffList tone="loss" title={`Pierde ${entryImpact.lostPermissions.length} ${entryImpact.lostPermissions.length === 1 ? 'permiso' : 'permisos'}`} permissions={entryImpact.lostPermissions} />
      </div>
      {impact.teachingAssignmentCount > 0 && (
        <Notice tone="danger" role="alert" title={`No se puede cambiar el rol: tiene ${impact.teachingAssignmentCount} ${impact.teachingAssignmentCount === 1 ? 'asignación docente' : 'asignaciones docentes'}.`}>
          Reasignalas antes de confirmar.
          <ul className="mt-1.5 flex flex-col gap-0.5">
            {impact.teachingAssignments.map((assignment) => (
              <li key={`${assignment.kind}-${assignment.referenceId}`}>
                {TEACHING_KIND_LABELS[assignment.kind] ?? assignment.kind}: {assignment.label}
              </li>
            ))}
          </ul>
          <AssignmentResolutions assignments={impact.teachingAssignments} />
        </Notice>
      )}
      <Notice tone="warning" className="flex items-start gap-2">
        <LogOut className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
        <span>
          <b>{staffFullName(person)}</b> pierde la sesión abierta y tiene que volver a ingresar{toRoles.length > 1 ? ' y elegir con qué rol entrar' : ' con su nuevo rol'}.
        </span>
      </Notice>
      <div className="flex flex-col gap-1.5">
        <div className="flex justify-between gap-2">
          <Label htmlFor={REASON_ID}>Motivo del cambio (obligatorio)</Label>
          <small className="font-medium tabular-nums text-ink-faint" aria-live="polite">
            {reason.length}/{MAX_REASON_LENGTH}
          </small>
        </div>
        <Textarea
          id={REASON_ID}
          value={reason}
          onChange={(event) => onReasonChange(event.target.value)}
          onBlur={onReasonBlur}
          maxLength={MAX_REASON_LENGTH}
          rows={3}
          aria-invalid={showReasonError}
          aria-describedby={showReasonError ? `${REASON_HINT_ID} ${REASON_ERROR_ID}` : REASON_HINT_ID}
        />
        <p id={REASON_HINT_ID} className="text-size-12 text-ink-faint">
          Mínimo {MIN_REASON_LENGTH} caracteres. Queda en la auditoría.
        </p>
        {showReasonError && (
          <p id={REASON_ERROR_ID} className="text-size-12 font-semibold text-danger-ink">
            Escribí un motivo de al menos {MIN_REASON_LENGTH} caracteres.
          </p>
        )}
      </div>
      {serverError && (
        <Notice tone="danger" role="alert">
          {serverError}
        </Notice>
      )}
    </div>
  );
}

export function ChangeStaffRoleDialog({ person, grid, onClose }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const [step, setStep] = useState('choose');
  const [toRoles, setToRoles] = useState(() => person.roles.filter((role) => role !== DIRECTOR_ROLE));
  const rolesQuery = useRoles();
  const labelOf = useRoleLabel();
  const [reason, setReason] = useState('');
  const [reasonTouched, setReasonTouched] = useState(false);
  const [serverError, setServerError] = useState(null);
  const changeRole = useChangeStaffRole();
  const { usuario } = useAuth();
  const manageable = manageableStaffRoles(usuario?.roles);
  const managesAll = usuario?.roles?.includes(DIRECTOR_ROLE);
  const roleOptions = assignableRoles(rolesQuery.data).map((role) => (managesAll || manageable.includes(role.id) ? role : { ...role, lockedReason: 'Solo Dirección asigna o quita este rol.' }));
  const impactQuery = useRoleChangeImpact({ fromRoles: person.roles, toRoles, personId: person.id, enabled: step === 'confirm' });
  const entryFrom = entryRole(person.roles, rolesQuery.data);
  const entryTo = entryRole(toRoles, rolesQuery.data);
  const entryImpactQuery = useRoleChangeImpact({
    fromRoles: [entryFrom].filter(Boolean),
    toRoles: [entryTo].filter(Boolean),
    personId: person.id,
    enabled: step === 'confirm',
  });
  const hasAssignments = (impactQuery.data?.teachingAssignmentCount ?? 0) > 0;
  const reasonTooShort = reason.trim().length < MIN_REASON_LENGTH;
  const stepNumber = step === 'choose' ? 1 : 2;
  const title = `Roles de ${staffFullName(person)}`;
  const unchangedSelection = toRoles.length === 0 || sameRoleSet(person.roles, toRoles);

  const confirm = async () => {
    setReasonTouched(true);
    if (reasonTooShort || hasAssignments) return;
    setServerError(null);
    try {
      await changeRole.mutateAsync({ personId: person.id, roles: toRoles, reason: reason.trim() });
      toast.success(`${staffFullName(person)} ahora es ${staffRolesLabel(toRoles, labelOf)}.`);
      onClose();
    } catch (failure) {
      setServerError(describeMutationFailure(failure));
    }
  };

  const body = (
    <div className="flex min-h-0 flex-col gap-4 overflow-y-auto">
      <div className="flex flex-col gap-1.5">
        <p className="text-size-12 font-semibold text-ink-soft">Paso {stepNumber} de 2</p>
        <Stepper pasos={ROLE_CHANGE_STEPS} pasoActual={step} />
      </div>
      {step === 'choose' ? (
        <RoleToggleList legend="Roles" idPrefix="staff-role-change" roles={roleOptions} selected={toRoles} onChange={setToRoles} />
      ) : (
        <ConfirmStep
          person={person}
          toRoles={toRoles}
          entryFrom={entryFrom}
          entryTo={entryTo}
          grid={grid}
          impactQuery={impactQuery}
          entryImpactQuery={entryImpactQuery}
          reason={reason}
          onReasonChange={setReason}
          reasonTouched={reasonTouched}
          onReasonBlur={() => setReasonTouched(true)}
          serverError={serverError}
        />
      )}
    </div>
  );

  const actions =
    step === 'choose' ? (
      <>
        <Button type="button" variant="outline" className={ACTION_BUTTON} onClick={onClose}>
          Cancelar
        </Button>
        <Button type="button" variant="primary" className={ACTION_BUTTON} disabled={unchangedSelection} onClick={() => setStep('confirm')}>
          Continuar
        </Button>
      </>
    ) : (
      <>
        <Button type="button" variant="outline" className={ACTION_BUTTON} disabled={changeRole.isPending} onClick={() => setStep('choose')}>
          Volver
        </Button>
        <Button type="button" variant="primary" className={ACTION_BUTTON} loading={changeRole.isPending} disabled={!impactQuery.data || !entryImpactQuery.data || hasAssignments} onClick={confirm}>
          Confirmar cambio
        </Button>
      </>
    );

  const handleOpenChange = (open) => {
    if (!open && !changeRole.isPending) onClose();
  };

  if (compact) {
    return (
      <Sheet open onOpenChange={handleOpenChange}>
        <SheetContent side="bottom" className={cn('max-h-[88vh] overflow-y-auto rounded-t-control p-4')}>
          <SheetHeader>
            <SheetTitle>{title}</SheetTitle>
            <SheetDescription>Hoy es {staffRolesLabel(person.roles, labelOf)}.</SheetDescription>
          </SheetHeader>
          {body}
          <SheetFooter className="flex-row justify-end gap-2">{actions}</SheetFooter>
        </SheetContent>
      </Sheet>
    );
  }

  return (
    <Dialog open onOpenChange={handleOpenChange}>
      <DialogContent className="flex max-h-[calc(100dvh-2rem)] flex-col sm:max-w-170">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>Hoy es {staffRolesLabel(person.roles, labelOf)}.</DialogDescription>
        </DialogHeader>
        {body}
        <DialogFooter>{actions}</DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
