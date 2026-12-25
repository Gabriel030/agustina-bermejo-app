import { useState } from 'react';
import { AlertCircle, CalendarClock, Check } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { Card } from '@/components/Card';
import { ChangesTable } from '@/components/ChangesTable';
import { FieldError } from '@/components/FieldError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useExamBoardSettings, useSaveExamBoardSettings } from '../hooks/useExamBoardSettings';
import {
  CONFIGURE_EXAM_BOARD_SETTINGS_PERMISSION,
  PRESIDENT_MODE_LABEL,
  examBoardSettingsChangeRows,
  examBoardSettingsDraft,
  examBoardSettingsPayload,
  validateCloseDays,
} from '../lib/examBoardSettings';

function ExamBoardSettingsEditor({ settings }) {
  const save = useSaveExamBoardSettings();
  const [edits, setEdits] = useState({});
  const [saved, setSaved] = useState(false);
  const [saveError, setSaveError] = useState(null);
  const draft = { ...examBoardSettingsDraft(settings), ...edits };
  const rows = examBoardSettingsChangeRows(settings, draft);
  const daysError = validateCloseDays(draft.registrationClosesDaysBefore);
  const canSave = rows.length > 0 && !daysError;

  function edit(changes) {
    setEdits((current) => ({ ...current, ...changes }));
    setSaved(false);
    setSaveError(null);
  }

  function discard() {
    setEdits({});
    setSaveError(null);
  }

  async function submit() {
    setSaveError(null);
    try {
      await save.mutateAsync(examBoardSettingsPayload(draft));
      setEdits({});
      setSaved(true);
      toast.success('Parámetros de mesas guardados.');
    } catch (error) {
      setSaveError(describeError(error).message);
    }
  }

  return (
    <>
      {saved && (
        <Notice tone="success" icon={Check} role="status" title="Guardado.">
          Rige para las mesas que se creen desde ahora.
        </Notice>
      )}
      {saveError && (
        <Notice tone="danger" icon={AlertCircle} role="alert">
          {saveError} Tus cambios siguen acá.
        </Notice>
      )}
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="exam-board-close-days">Días de antelación para cerrar la inscripción</Label>
        <Input
          id="exam-board-close-days"
          inputMode="numeric"
          autoComplete="off"
          className="min-h-11 w-28 tabular-nums md:min-h-8"
          value={draft.registrationClosesDaysBefore}
          aria-invalid={daysError ? 'true' : undefined}
          aria-describedby={daysError ? 'exam-board-close-days-error' : 'exam-board-close-days-hint'}
          onChange={(event) => edit({ registrationClosesDaysBefore: event.target.value })}
        />
        <p id="exam-board-close-days-hint" className="text-size-12 text-ink-faint">Las mesas ya creadas no cambian solas.</p>
        <FieldError id="exam-board-close-days-error">{daysError}</FieldError>
      </div>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="exam-board-default-president">Presidente por defecto</Label>
        <NativeSelect className="[&_select]:h-11 md:[&_select]:h-8" id="exam-board-default-president" value={draft.defaultPresidentMode} onChange={(event) => edit({ defaultPresidentMode: event.target.value })}>
          {Object.entries(PRESIDENT_MODE_LABEL).map(([mode, label]) => (
            <NativeSelectOption key={mode} value={mode}>
              {label}
            </NativeSelectOption>
          ))}
        </NativeSelect>
        <p className="text-size-12 text-ink-faint">El presidente es siempre obligatorio en cada mesa.</p>
      </div>
      <p className="text-size-12-5 text-ink-faint">El libro y el folio se cargan en cada mesa hasta confirmar el libro matriz del instituto.</p>
      {rows.length > 0 && (
        <section aria-label="Cambios por aplicar" className="flex flex-col gap-3 border-t border-border pt-4">
          <h3 className="font-heading text-size-14 font-semibold text-ink">Cambios por aplicar</h3>
          <ChangesTable rows={rows} />
        </section>
      )}
      <div className="flex flex-wrap items-center justify-end gap-2">
        <span className="mr-auto text-size-13 text-ink-soft">{rows.length === 0 ? 'Sin cambios en mesas' : `${rows.length} ${rows.length === 1 ? 'cambio en mesas' : 'cambios en mesas'}`}</span>
        <Button type="button" variant="outline" className="min-h-11 md:min-h-8" disabled={rows.length === 0 || save.isPending} onClick={discard}>
          Descartar cambios de mesas
        </Button>
        <Button type="button" variant="primary" className="min-h-11 md:min-h-8" disabled={!canSave} loading={save.isPending} onClick={submit}>
          Guardar parámetros
        </Button>
      </div>
    </>
  );
}

export function ExamBoardSettingsCard() {
  const { permissionCodes } = useMyPermissions();
  const allowed = permissionCodes?.has(CONFIGURE_EXAM_BOARD_SETTINGS_PERMISSION) ?? false;
  const query = useExamBoardSettings({ enabled: allowed });

  let content;
  if (permissionCodes && !allowed) {
    content = <ReadOnlyNotice>Para ver y cambiar los parámetros de mesas hace falta el permiso de configuración de mesas.</ReadOnlyNotice>;
  } else if (query.isError) {
    content = <LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="los parámetros de mesas" distinguishForbidden />;
  } else if (!query.data) {
    content = (
      <div className="flex flex-col gap-3" role="status" aria-label="Cargando parámetros de mesas">
        <Skeleton className="h-10 w-full" />
        <Skeleton className="h-10 w-full" />
      </div>
    );
  } else {
    content = <ExamBoardSettingsEditor settings={query.data} />;
  }

  return (
    <Card className="flex flex-col gap-4 p-5" aria-labelledby="exam-board-settings-title">
      <h2 id="exam-board-settings-title" className="flex items-center gap-2 font-heading text-size-17 font-semibold text-ink">
        <CalendarClock aria-hidden="true" className="size-4 text-primary" />
        Mesas de examen
      </h2>
      {content}
    </Card>
  );
}
