import { useState } from 'react';
import { useForm, useFormState, useWatch } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Info } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Notice } from '@/components/Notice';
import { ALL_PROGRAMS_LABEL } from '@/features/enrollment';
import { SessionCancelDialog } from '@/features/informative-sessions/components/SessionCancelDialog';
import { SessionOverlay } from '@/features/informative-sessions/components/SessionOverlay';
import { useCancelInformativeSession, useSaveInformativeSession } from '@/features/informative-sessions/hooks/useSessionMutations';
import { CANCEL_FAILED_MESSAGE, SAVE_FAILED_MESSAGE, describeMutationFailure } from '@/features/informative-sessions/lib/sessionErrors';
import {
  SESSION_TITLE_MAX,
  buildSessionSchema,
  sessionFormChanged,
  toFormValues,
  toSessionPayload,
} from '@/features/informative-sessions/lib/sessionForm';

function FieldError({ id, message }) {
  if (!message) return null;
  return (
    <span id={id} className="text-size-12 text-danger-ink">
      {message}
    </span>
  );
}

function Field({ children }) {
  return <div className="flex flex-col gap-1.5">{children}</div>;
}

const OPTIONAL = <span className="font-normal text-ink-faint">(opcional)</span>;

export function SessionFormDialog({ session, programs, onClose }) {
  const editing = Boolean(session);
  const registrations = session?.registrationCount ?? 0;
  const initial = toFormValues(session);
  const save = useSaveInformativeSession(session?.id);
  const cancel = useCancelInformativeSession(session?.id);
  const [confirmingCancel, setConfirmingCancel] = useState(false);
  const form = useForm({
    resolver: zodResolver(buildSessionSchema({ registrations })),
    defaultValues: initial,
  });
  const { register, handleSubmit, setValue, control } = form;
  const { errors, isDirty } = useFormState({ control });
  const values = useWatch({ control });
  const modality = values.modality ?? initial.modality;
  const hasProgramOutsideList = session?.relatedProgramId != null && !programs.some((program) => program.id === session.relatedProgramId);

  function submit(submitted) {
    save.mutate(toSessionPayload(submitted), {
      onSuccess: () => {
        toast.success(editing ? 'Cambios guardados' : 'Reunión creada');
        onClose();
      },
    });
  }

  function confirmCancel(reason) {
    cancel.mutate(reason, {
      onSuccess: () => {
        toast.success('Reunión cancelada');
        onClose();
      },
    });
  }

  const saveMessage = save.isError ? describeMutationFailure(save.error, SAVE_FAILED_MESSAGE) : null;
  const cancelMessage = cancel.isError ? describeMutationFailure(cancel.error, CANCEL_FAILED_MESSAGE) : null;
  const showChangeNote = editing && registrations > 0 && sessionFormChanged({ ...initial, ...values }, initial);

  return (
    <>
      <SessionOverlay
        title={editing ? 'Editar reunión' : 'Nueva reunión'}
        description={
          editing
            ? `${registrations} ${registrations === 1 ? 'persona reservó' : 'personas reservaron'} lugar`
            : 'Programá una reunión para el alumnado.'
        }
        pending={save.isPending}
        onRequestClose={onClose}
      >
        <form noValidate onSubmit={handleSubmit(submit)} className="flex flex-col gap-4">
          <fieldset disabled={save.isPending} className="m-0 flex min-w-0 flex-col gap-4 border-0 p-0">
            <Field>
              <Label htmlFor="session-title">Título</Label>
              <Input
                id="session-title"
                maxLength={SESSION_TITLE_MAX}
                aria-invalid={Boolean(errors.title)}
                aria-describedby={errors.title ? 'session-title-error' : undefined}
                {...register('title')}
              />
              <FieldError id="session-title-error" message={errors.title?.message} />
            </Field>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <Field>
                <Label htmlFor="session-date">Fecha</Label>
                <Input
                  id="session-date"
                  type="date"
                  className="tabular-nums"
                  aria-invalid={Boolean(errors.date)}
                  aria-describedby={errors.date ? 'session-date-error' : undefined}
                  {...register('date')}
                />
                <FieldError id="session-date-error" message={errors.date?.message} />
              </Field>
              <Field>
                <Label htmlFor="session-time">Hora (24 h)</Label>
                <Input
                  id="session-time"
                  inputMode="numeric"
                  placeholder="HH:MM"
                  maxLength={5}
                  className="tabular-nums"
                  aria-invalid={Boolean(errors.time)}
                  aria-describedby={errors.time ? 'session-time-error' : undefined}
                  {...register('time')}
                />
                <FieldError id="session-time-error" message={errors.time?.message} />
              </Field>
            </div>
            <Field>
              <span id="session-modality-label" className="text-sm leading-none font-medium">
                Modalidad
              </span>
              <RadioGroup
                aria-labelledby="session-modality-label"
                value={modality}
                onValueChange={(next) => setValue('modality', next, { shouldDirty: true })}
                className="flex flex-wrap gap-5"
              >
                <div className="flex min-h-8 items-center gap-2 max-md:min-h-11">
                  <RadioGroupItem id="session-modality-online" value="ONLINE" />
                  <Label htmlFor="session-modality-online" className="text-size-14 font-normal">
                    Online
                  </Label>
                </div>
                <div className="flex min-h-8 items-center gap-2 max-md:min-h-11">
                  <RadioGroupItem id="session-modality-in-person" value="IN_PERSON" />
                  <Label htmlFor="session-modality-in-person" className="text-size-14 font-normal">
                    Presencial
                  </Label>
                </div>
              </RadioGroup>
            </Field>
            <Field>
              <Label htmlFor="session-place">{modality === 'ONLINE' ? 'Enlace de la reunión' : 'Lugar'}</Label>
              <Input
                id="session-place"
                type={modality === 'ONLINE' ? 'url' : 'text'}
                placeholder={modality === 'ONLINE' ? 'https://' : 'Sede, aula'}
                aria-invalid={Boolean(errors.place)}
                aria-describedby={errors.place ? 'session-place-error' : undefined}
                {...register('place')}
              />
              <FieldError id="session-place-error" message={errors.place?.message} />
            </Field>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <Field>
                <Label htmlFor="session-program">Carrera {OPTIONAL}</Label>
                <NativeSelect id="session-program" {...register('programId')}>
                  <NativeSelectOption value="">{ALL_PROGRAMS_LABEL}</NativeSelectOption>
                  {hasProgramOutsideList && <NativeSelectOption value={String(session.relatedProgramId)}>Carrera actual</NativeSelectOption>}
                  {programs.map((program) => (
                    <NativeSelectOption key={program.id} value={String(program.id)}>
                      {program.name}
                    </NativeSelectOption>
                  ))}
                </NativeSelect>
              </Field>
              <Field>
                <Label htmlFor="session-capacity">Lugares {OPTIONAL}</Label>
                <Input
                  id="session-capacity"
                  type="number"
                  min={1}
                  inputMode="numeric"
                  placeholder="Sin tope"
                  className="tabular-nums"
                  aria-invalid={Boolean(errors.capacity)}
                  aria-describedby={errors.capacity ? 'session-capacity-error' : 'session-capacity-hint'}
                  {...register('capacity')}
                />
                <FieldError id="session-capacity-error" message={errors.capacity?.message} />
                {!errors.capacity && (
                  <span id="session-capacity-hint" className="text-size-12 text-ink-soft">
                    {editing && registrations > 0 ? `Ya hay ${registrations} reservas.` : 'Vacío = sin tope.'}
                  </span>
                )}
              </Field>
            </div>
          </fieldset>
          {showChangeNote && (
            <Notice className="flex items-start gap-2">
              <Info className="mt-px size-4 shrink-0" aria-hidden="true" />
              <span>Si cambiás fecha o modalidad, las {registrations} reservas se mantienen. Avisales por otro medio.</span>
            </Notice>
          )}
          {saveMessage && (
            <Notice tone="danger" role="alert">
              {saveMessage}
            </Notice>
          )}
          <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
            {editing && (
              <Button type="button" variant="destructive" className="sm:mr-auto" disabled={save.isPending} onClick={() => setConfirmingCancel(true)}>
                Cancelar reunión
              </Button>
            )}
            <Button type="button" variant="outline" disabled={save.isPending} onClick={onClose}>
              Volver
            </Button>
            <Button type="submit" variant="primary" loading={save.isPending}>
              {editing ? 'Guardar cambios' : 'Crear reunión'}
            </Button>
          </div>
        </form>
      </SessionOverlay>
      {editing && confirmingCancel && (
        <SessionCancelDialog
          session={session}
          hasUnsavedChanges={isDirty}
          pending={cancel.isPending}
          errorMessage={cancelMessage}
          onConfirm={confirmCancel}
          onClose={() => {
            cancel.reset();
            setConfirmingCancel(false);
          }}
        />
      )}
    </>
  );
}
