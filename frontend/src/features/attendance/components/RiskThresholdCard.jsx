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
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useRiskThresholdSettings, useSaveRiskThresholdSettings } from '@/features/attendance/hooks/useRiskThreshold';
import { validateRiskThreshold } from '@/features/attendance/lib/absenceTypes';

function buildRows(settings, draft) {
  const next = Number(draft);
  const delta = next - settings.nearLimitPercent;
  return [
    {
      key: 'threshold',
      label: 'Porcentaje de las inasistencias permitidas',
      today: `${settings.nearLimitPercent} %`,
      next: `${next} %`,
      difference: `${delta > 0 ? '+' : ''}${delta} ${Math.abs(delta) === 1 ? 'punto' : 'puntos'}`,
      unchanged: delta === 0,
    },
  ];
}

function Editor({ settings }) {
  const save = useSaveRiskThresholdSettings();
  const [draft, setDraft] = useState(String(settings.nearLimitPercent));
  const [touched, setTouched] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [saveError, setSaveError] = useState(null);

  const error = validateRiskThreshold(draft);
  const dirty = draft.trim() !== String(settings.nearLimitPercent);

  function discard() {
    setDraft(String(settings.nearLimitPercent));
    setTouched(false);
    setSaveError(null);
  }

  function review() {
    setTouched(true);
    if (error) return;
    setSaveError(null);
    setConfirming(true);
  }

  async function apply() {
    try {
      await save.mutateAsync({ nearLimitPercent: Number(draft) });
      setConfirming(false);
      toast.success('Umbral de riesgo guardado');
    } catch (failure) {
      setConfirming(false);
      setSaveError(describeError(failure, { fallback: 'No pudimos guardar el umbral. Probá de nuevo en unos minutos.' }).message);
    }
  }

  return (
    <>
      <div className="flex max-w-xs flex-col gap-1.5">
        <Label htmlFor="risk-threshold">Porcentaje de las inasistencias permitidas (%)</Label>
        <div className="flex items-center gap-2">
          <Input
            id="risk-threshold"
            inputMode="numeric"
            maxLength={3}
            autoComplete="off"
            className="w-28"
            value={draft}
            aria-invalid={touched && error ? 'true' : undefined}
            aria-describedby={touched && error ? 'risk-threshold-error' : 'risk-threshold-hint'}
            onChange={(event) => setDraft(event.target.value)}
          />
          <span aria-hidden="true" className="text-size-14 text-ink-soft">%</span>
        </div>
        {touched && error ? (
          <FieldError id="risk-threshold-error">{error}</FieldError>
        ) : (
          <p id="risk-threshold-hint" className="text-size-12 text-ink-faint">Número entero entre 1 y 100. Valor inicial: 80.</p>
        )}
      </div>
      {saveError && (
        <Notice tone="danger" icon={AlertCircle} title="No pudimos guardar el umbral" role="alert">
          {saveError}
        </Notice>
      )}
      {dirty && (
        <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="outline" onClick={discard}>Descartar</Button>
          <Button type="button" disabled={touched && Boolean(error)} onClick={review}>Revisar cambios</Button>
        </div>
      )}
      <ConfirmActionDialog
        open={confirming}
        onOpenChange={setConfirming}
        title="Cambio del umbral de riesgo"
        description="Cambia qué alumnos figuran como cerca del máximo. Las inasistencias cargadas no se modifican."
        confirmLabel="Aplicar umbral"
        confirmVariant="default"
        pending={save.isPending}
        onConfirm={apply}
      >
        {confirming && <ChangesTable rows={buildRows(settings, draft)} />}
      </ConfirmActionDialog>
    </>
  );
}

export function RiskThresholdCard() {
  const query = useRiskThresholdSettings();
  return (
    <Card className="flex flex-col gap-3 p-4 md:p-5">
      <div>
        <h2 className="font-heading text-size-17 font-semibold text-ink">Umbral de riesgo</h2>
        <p className="text-size-13 text-ink-soft">Con qué porcentaje de las inasistencias permitidas un alumno pasa a figurar como cerca del máximo.</p>
      </div>
      {query.isPending && <Skeleton className="h-24 w-full" aria-busy="true" />}
      {query.isError && <LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="el umbral de riesgo" />}
      {query.data && <Editor key={query.data.nearLimitPercent} settings={query.data} />}
    </Card>
  );
}
