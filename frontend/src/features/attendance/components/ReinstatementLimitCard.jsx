import { useState } from 'react';
import { AlertCircle } from 'lucide-react';
import { Card } from '@/components/Card';
import { ChangesTable } from '@/components/ChangesTable';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { FieldError } from '@/components/FieldError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useReinstatementSettings, useSaveReinstatementSettings } from '@/features/attendance/hooks/useReinstatement';
import { validateReinstatementCap } from '@/features/attendance/lib/absenceTypes';

function buildRows(settings, cap) {
  const nextCap = Number(cap);
  const delta = settings.enabled ? nextCap - settings.maxPerStudentAndCycle : null;
  return [
    {
      key: 'enabled',
      label: 'Reincorporaciones',
      today: settings.enabled ? 'Habilitadas' : 'Deshabilitadas',
      next: 'Habilitadas',
      difference: settings.enabled ? 'Sin cambio' : 'Cambia',
      unchanged: settings.enabled,
    },
    {
      key: 'cap',
      label: 'Tope por alumno y ciclo',
      today: settings.enabled ? String(settings.maxPerStudentAndCycle) : 'Sin fijar',
      next: String(nextCap),
      difference: delta === null ? 'Nuevo' : `${delta > 0 ? '+' : ''}${delta}`,
      unchanged: delta === 0,
    },
  ];
}

function Editor({ settings }) {
  const save = useSaveReinstatementSettings();
  const [enabledDraft, setEnabledDraft] = useState(settings.enabled);
  const [capDraft, setCapDraft] = useState(settings.enabled ? String(settings.maxPerStudentAndCycle) : '');
  const [touched, setTouched] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [saveError, setSaveError] = useState(null);

  const capError = enabledDraft ? validateReinstatementCap(capDraft) : null;
  const dirty = enabledDraft !== settings.enabled || (enabledDraft && capDraft.trim() !== String(settings.maxPerStudentAndCycle ?? ''));
  const canSave = enabledDraft && dirty;

  function discard() {
    setEnabledDraft(settings.enabled);
    setCapDraft(settings.enabled ? String(settings.maxPerStudentAndCycle) : '');
    setTouched(false);
    setSaveError(null);
  }

  function review() {
    setTouched(true);
    if (capError) return;
    setSaveError(null);
    setConfirming(true);
  }

  async function apply() {
    try {
      await save.mutateAsync({ maxPerStudentAndCycle: Number(capDraft) });
      setConfirming(false);
      toast.success('Tope de reincorporaciones guardado');
    } catch (error) {
      setConfirming(false);
      setSaveError(describeError(error, { fallback: 'No pudimos guardar el tope. Probá de nuevo en unos minutos.' }).message);
    }
  }

  return (
    <>
      {!settings.enabled && (
        <Notice tone="warning" icon={AlertCircle} title="Reincorporación deshabilitada">
          Nadie puede reincorporar alumnos libres hasta que la habilites y fijes un tope. No hay valor por defecto.
        </Notice>
      )}
      <label className="flex min-h-11 w-fit cursor-pointer items-center gap-3">
        <Switch checked={enabledDraft} onCheckedChange={setEnabledDraft} disabled={settings.enabled} aria-label="Permitir reincorporaciones" />
        <span className="text-size-14 font-semibold text-ink">Permitir reincorporaciones</span>
      </label>
      {settings.enabled && <p className="text-size-12 text-ink-faint">Una vez habilitadas, solo se puede cambiar el tope.</p>}
      <div className="flex max-w-xs flex-col gap-1.5">
        <Label htmlFor="reinstatement-cap">Tope por alumno y ciclo</Label>
        <Input
          id="reinstatement-cap"
          inputMode="numeric"
          autoComplete="off"
          placeholder="Ej.: 1"
          disabled={!enabledDraft}
          value={capDraft}
          aria-invalid={touched && capError ? 'true' : undefined}
          aria-describedby={touched && capError ? 'reinstatement-cap-error' : 'reinstatement-cap-hint'}
          onChange={(event) => setCapDraft(event.target.value)}
        />
        {touched && capError ? (
          <FieldError id="reinstatement-cap-error">{capError}</FieldError>
        ) : (
          <p id="reinstatement-cap-hint" className="text-size-12 text-ink-faint">Número entero, mínimo 1.</p>
        )}
      </div>
      {saveError && (
        <Notice tone="danger" icon={AlertCircle} title="No pudimos guardar el tope" role="alert">
          {saveError}
        </Notice>
      )}
      {canSave && (
        <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="outline" onClick={discard}>Descartar</Button>
          <Button type="button" disabled={touched && Boolean(capError)} onClick={review}>Revisar cambios</Button>
        </div>
      )}
      <ConfirmActionDialog
        open={confirming}
        onOpenChange={setConfirming}
        title="Cambios del tope de reincorporaciones"
        description="Cambia quién puede reincorporarse de ahora en más. Las reincorporaciones ya hechas no se modifican."
        confirmLabel="Aplicar tope"
        confirmVariant="default"
        pending={save.isPending}
        onConfirm={apply}
      >
        {confirming && <ChangesTable rows={buildRows(settings, capDraft)} />}
      </ConfirmActionDialog>
    </>
  );
}

export function ReinstatementLimitCard() {
  const query = useReinstatementSettings();
  return (
    <Card className="flex flex-col gap-3 p-4 md:p-5">
      <div>
        <h2 className="font-heading text-size-17 font-semibold text-ink">Reincorporaciones</h2>
        <p className="text-size-13 text-ink-soft">Cuántas veces puede reincorporarse un alumno libre por inasistencias en un ciclo.</p>
      </div>
      {query.isPending && <Skeleton className="h-24 w-full" aria-busy="true" />}
      {query.isError && <LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="el tope de reincorporaciones" />}
      {query.data && <Editor key={`${query.data.enabled}-${query.data.maxPerStudentAndCycle}`} settings={query.data} />}
    </Card>
  );
}
