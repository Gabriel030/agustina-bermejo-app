import { useState } from 'react';
import { CalendarDays, Lock, TriangleAlert } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { ClassroomWeekOccupancy } from '@/features/academic-structure/components/ClassroomWeekOccupancy';
import {
  useCreateClassroom,
  useDeactivateClassroom,
  useReactivateClassroom,
  useUpdateClassroom,
} from '@/features/academic-structure/hooks/useClassrooms';
import {
  emptyClassroomForm,
  findInactiveHomonym,
  isClassroomFormDirty,
  validateClassroomForm,
} from '@/features/academic-structure/lib/classrooms';

function FieldError({ id, children }) {
  if (!children) return null;
  return (
    <span id={id} className="text-size-12 font-semibold text-danger">
      {children}
    </span>
  );
}

function StateZone({ classroom, dirty, pending, onDeactivate, onReactivate }) {
  const [confirming, setConfirming] = useState(false);
  const inUse = classroom.activeSectionCount ?? 0;

  if (classroom.status !== 'ACTIVE') {
    return (
      <div className="flex flex-col items-start gap-2 border-t border-border pt-4">
        <span className="text-size-13 font-bold text-ink">Estado del aula</span>
        <p className="text-size-12 text-ink-soft">Inactiva: no aparece al armar la oferta.</p>
        <Button type="button" variant="outline" disabled={pending} onClick={onReactivate}>
          Reactivar aula
        </Button>
      </div>
    );
  }
  if (inUse > 0) {
    return (
      <div className="flex flex-col items-start gap-2 border-t border-border pt-4">
        <span className="text-size-13 font-bold text-ink">Estado del aula</span>
        <p className="flex items-center gap-1.5 text-size-12 text-ink-soft">
          <Lock className="size-3.5" aria-hidden="true" />
          No se puede desactivar: {inUse === 1 ? '1 comisión la usa' : `${inUse} comisiones la usan`} en este período. Reasignala primero.
        </p>
        <Button type="button" variant="outline" disabled>
          Desactivar aula
        </Button>
      </div>
    );
  }
  if (dirty) {
    return (
      <div className="flex flex-col items-start gap-2 border-t border-border pt-4">
        <span className="text-size-13 font-bold text-ink">Estado del aula</span>
        <p className="text-size-12 text-ink-soft">Guardá los cambios antes de cambiar el estado.</p>
        <Button type="button" variant="outline" disabled>
          Desactivar aula
        </Button>
      </div>
    );
  }
  if (confirming) {
    return (
      <div className="flex flex-col items-start gap-2 border-t border-border pt-4">
        <span className="text-size-13 font-bold text-ink">Estado del aula</span>
        <Notice tone="warning" icon={TriangleAlert} role="alert" title={`¿Desactivar ${classroom.name}?`} className="w-full">
          Deja de aparecer al armar la oferta. Podés reactivarla cuando quieras.
        </Notice>
        <div className="flex gap-2">
          <Button type="button" variant="destructive" disabled={pending} onClick={onDeactivate}>
            Confirmar desactivación
          </Button>
          <Button type="button" variant="ghost" onClick={() => setConfirming(false)}>
            Cancelar
          </Button>
        </div>
      </div>
    );
  }
  return (
    <div className="flex flex-col items-start gap-2 border-t border-border pt-4">
      <span className="text-size-13 font-bold text-ink">Estado del aula</span>
      <Button type="button" variant="outline" className="text-danger" onClick={() => setConfirming(true)}>
        Desactivar aula
      </Button>
    </div>
  );
}

export function ClassroomSheet({ classroom, classrooms, termId, onClose, onOpenClassroom }) {
  const isNew = !classroom;
  const editable = isNew || classroom.status === 'ACTIVE';
  const [form, setForm] = useState(() => emptyClassroomForm(classroom));
  const [serverError, setServerError] = useState(null);
  const [showOccupancy, setShowOccupancy] = useState(false);
  const create = useCreateClassroom();
  const update = useUpdateClassroom();
  const deactivate = useDeactivateClassroom();
  const reactivate = useReactivateClassroom();
  const pending = create.isPending || update.isPending || deactivate.isPending || reactivate.isPending;

  const dirty = isClassroomFormDirty(form, classroom);
  const errors = validateClassroomForm(form, { classrooms, classroom });
  const showErrors = dirty ? errors : {};
  const homonym = showErrors.name ? findInactiveHomonym(classrooms, form.name, classroom?.id) : null;
  const sections = classroom?.activeSectionCount ?? 0;

  function run(mutation, variables, successMessage) {
    setServerError(null);
    mutation.mutate(variables, {
      onSuccess: () => {
        toast.success(successMessage);
        onClose();
      },
      onError: (error) => setServerError(describeError(error, { fallback: 'No pudimos guardar el cambio. Probá de nuevo.' })),
    });
  }

  function handleSave() {
    const body = { name: form.name.trim(), capacity: Number(form.capacity) };
    if (isNew) run(create, body, 'Aula creada');
    else run(update, { id: classroom.id, ...body }, 'Cambios guardados');
  }

  if (showOccupancy) {
    return (
      <Sheet open onOpenChange={(open) => !open && onClose()}>
        <SheetContent className="gap-0 p-0 sm:max-w-md">
          <SheetHeader>
            <SheetTitle>{classroom.name}</SheetTitle>
            <SheetDescription>Ocupación semanal en el período vigente.</SheetDescription>
          </SheetHeader>
          <div className="flex-1 overflow-auto px-4 pb-4">
            <ClassroomWeekOccupancy classroomId={classroom.id} classroomName={classroom.name} termId={termId} onBack={() => setShowOccupancy(false)} />
          </div>
        </SheetContent>
      </Sheet>
    );
  }

  return (
    <Sheet open onOpenChange={(open) => !open && onClose()}>
      <SheetContent className="gap-0 p-0 sm:max-w-md">
        <SheetHeader>
          <SheetTitle>{isNew ? 'Nueva aula' : classroom.name}</SheetTitle>
          <SheetDescription>
            {isNew ? 'Se podrá asignar a las comisiones apenas la guardes.' : classroom.status === 'ACTIVE' ? 'Aula activa' : 'Aula inactiva'}
          </SheetDescription>
        </SheetHeader>
        <div className="flex flex-1 flex-col gap-4 overflow-auto px-4 pb-4">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="classroom-name">Nombre</Label>
            <Input
              id="classroom-name"
              value={form.name}
              readOnly={!editable}
              aria-invalid={!!showErrors.name || undefined}
              aria-describedby={showErrors.name ? 'classroom-name-error' : undefined}
              onChange={(event) => setForm({ ...form, name: event.target.value })}
            />
            <FieldError id="classroom-name-error">{showErrors.name}</FieldError>
            {homonym && (
              <Button type="button" variant="link" className="h-auto justify-start p-0" onClick={() => onOpenClassroom(homonym)}>
                Abrir {homonym.name}
              </Button>
            )}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="classroom-capacity">Capacidad</Label>
            <Input
              id="classroom-capacity"
              type="number"
              min={1}
              value={form.capacity}
              readOnly={!editable}
              aria-invalid={!!showErrors.capacity || undefined}
              aria-describedby="classroom-capacity-help"
              onChange={(event) => setForm({ ...form, capacity: event.target.value })}
            />
            <span id="classroom-capacity-help" className="text-size-12 text-ink-soft">
              {classroom?.minimumCapacity
                ? `Plazas de la sala. Mínimo ${classroom.minimumCapacity}: es la comisión más numerosa que usa el aula.`
                : 'Plazas de la sala (personas).'}
            </span>
            <FieldError>{showErrors.capacity}</FieldError>
          </div>
          {serverError && (
            <Notice tone="danger" icon={TriangleAlert} role="alert" title="No se pudo guardar">
              {serverError}
            </Notice>
          )}
          {!isNew && (
            <div className="flex flex-col gap-2">
              <span className="flex items-center gap-2 text-size-13 font-semibold text-ink">
                Comisiones en el período vigente <StatusPill tone="accent">{sections}</StatusPill>
              </span>
              {sections === 0 && <span className="text-size-12 text-ink-soft">Ninguna comisión usa esta aula en el período.</span>}
              {termId && (
                <Button type="button" variant="link" className="h-auto justify-start gap-1.5 p-0" onClick={() => setShowOccupancy(true)}>
                  <CalendarDays aria-hidden="true" />
                  Ver ocupación semanal
                </Button>
              )}
            </div>
          )}
          {!isNew && (
            <StateZone
              classroom={classroom}
              dirty={dirty}
              pending={pending}
              onDeactivate={() => run(deactivate, classroom.id, 'Aula desactivada')}
              onReactivate={() => run(reactivate, classroom.id, 'Aula reactivada')}
            />
          )}
        </div>
        <SheetFooter className="flex-row justify-end gap-2 border-t border-border p-4">
          <Button type="button" variant="ghost" onClick={onClose}>
            Cancelar
          </Button>
          {editable && (
            <Button type="button" variant="primary" disabled={!dirty || Object.keys(errors).length > 0 || pending} onClick={handleSave}>
              {isNew ? 'Crear aula' : 'Guardar cambios'}
            </Button>
          )}
        </SheetFooter>
      </SheetContent>
    </Sheet>
  );
}
