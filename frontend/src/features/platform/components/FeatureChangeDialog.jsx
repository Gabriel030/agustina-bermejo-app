import { ChangesTable } from '@/components/ChangesTable';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { useState } from 'react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Textarea } from '@/components/ui/textarea';
import { FEATURE_CATALOG, BILLING_MODE_INFO, BILLING_CODE } from '@/features/platform/lib/featureCatalog';
import { changeRows, isSameState, requiresPreview, toChangeRequest } from '@/features/platform/lib/featureChangeRows';
import { featureErrorMessage, isStaleFeature } from '@/features/platform/lib/featureErrors';
import { useChangePlatformFeature } from '@/features/platform/hooks/useChangePlatformFeature';
import { usePreviewFeatureChange } from '@/features/platform/hooks/usePreviewFeatureChange';
import { useCountdown } from '@/features/platform/hooks/useCountdown';
import { FeatureImpactStep } from '@/features/platform/components/FeatureImpactStep';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Notice } from '@/components/Notice';

const REASON_MIN = 5;
const REASON_MAX = 500;

function titleOf(code, target) {
  const label = FEATURE_CATALOG[code].label;
  if (code === BILLING_CODE) return `Pasar Facturación a «${BILLING_MODE_INFO[target.mode].label}»`;
  return `${target.enabled ? 'Habilitar' : 'Deshabilitar'} ${label}`;
}

function DiffTable({ rows }) {
  const isCompactViewport = useMediaQuery('(max-width: 767px)');
  if (isCompactViewport) {
    return <ChangesTable rows={rows.map((row) => ({ key: row.label, label: row.label, today: row.today, next: row.next, difference: row.diff }))} />;
  }
  return (
    <Table className="w-full text-left text-size-14">
      <TableHeader>
        <TableRow className="text-size-12 text-ink-faint">
          <TableHead scope="col" className="py-1 pr-2 font-semibold"><span className="sr-only">Concepto</span></TableHead>
          <TableHead scope="col" className="py-1 pr-2 font-semibold">Hoy</TableHead>
          <TableHead scope="col" className="py-1 pr-2 font-semibold">Nuevo</TableHead>
          <TableHead scope="col" className="py-1 font-semibold">Diferencia</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {rows.map((row) => (
          <TableRow key={row.label} className="border-t border-line">
            <TableHead scope="row" className="h-auto py-1.5 pr-2 text-size-14 font-medium normal-case tracking-normal text-ink whitespace-normal">{row.label}</TableHead>
            <TableCell className="py-1.5 pr-2 text-ink-soft">{row.today}</TableCell>
            <TableCell className="py-1.5 pr-2 font-semibold text-ink">{row.next}</TableCell>
            <TableCell className="py-1.5 text-ink-soft">{row.diff}</TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}

export function FeatureChangeDialog({ change, features, onClose, onRefresh }) {
  const [reason, setReason] = useState('');
  const [reviewed, setReviewed] = useState(false);
  const mutation = useChangePlatformFeature();
  const code = change?.code;
  const target = change?.target;
  const current = change ? features.find((feature) => feature.code === code) : undefined;
  const alreadyThere = current ? isSameState(code, current, target) : false;
  const needsPreview = current ? !alreadyThere && requiresPreview(code, current, target) : false;
  const preview = usePreviewFeatureChange({ code, targetMode: target?.mode, enabled: needsPreview });
  const secondsLeft = useCountdown(preview.data?.confirmationExpiresAt);
  if (!change || !current) return null;

  const expired = secondsLeft === 0;
  const onImpactStep = needsPreview && (!reviewed || expired || !preview.data);
  const stale = mutation.isError && isStaleFeature(mutation.error);
  const failure = mutation.isError && !stale ? featureErrorMessage(mutation.error) : null;
  const reasonLength = reason.trim().length;
  const reasonValid = reasonLength >= REASON_MIN && reason.length <= REASON_MAX;

  function close() {
    mutation.reset();
    onClose();
  }

  function backToImpact() {
    mutation.reset();
    setReviewed(false);
    preview.refetch();
  }

  function confirm() {
    if (alreadyThere) {
      close();
      return;
    }
    if (stale) {
      onRefresh();
      mutation.reset();
      return;
    }
    if (onImpactStep) {
      setReviewed(true);
      return;
    }
    mutation.mutate(
      { code, version: current.version, request: toChangeRequest(code, target, reason, preview.data?.confirmationToken) },
      {
        onSuccess: close,
        onError: (error) => {
          if (error?.code === 'INVALID_TRANSITION_CONFIRMATION') backToImpact();
        },
      },
    );
  }

  const confirmLabel = alreadyThere ? 'Cerrar' : stale ? 'Recargar y reintentar' : onImpactStep ? 'Continuar' : 'Confirmar';
  const confirmDisabled = alreadyThere || stale ? false : onImpactStep ? !preview.data || expired : !reasonValid;

  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => !open && close()}
      title={titleOf(code, target)}
      description={
        onImpactStep
          ? 'Paso 1 de 2 · Mirá qué se ve afectado antes de seguir.'
          : needsPreview
            ? 'Paso 2 de 2 · Revisá qué cambia y escribí el motivo. El cambio queda en el historial.'
            : 'Revisá qué cambia antes de confirmar. El cambio queda en el historial con tu motivo.'
      }
      confirmLabel={confirmLabel}
      confirmVariant="primary"
      pending={mutation.isPending}
      confirmDisabled={confirmDisabled}
      onConfirm={confirm}
    >
      <div className="flex flex-col gap-3">
        {stale && (
          <Notice tone="warning" role="alert">
            <b>{featureErrorMessage(mutation.error)}</b> Recargá para ver cómo quedó; tu motivo se conserva.
          </Notice>
        )}
        {alreadyThere && (
          <Notice tone="accent" role="status">
            <b>Ya estaba así.</b> No hace falta confirmar.
          </Notice>
        )}
        {onImpactStep && !alreadyThere && (
          <FeatureImpactStep query={preview} secondsLeft={secondsLeft} onRecalculate={backToImpact} />
        )}
        {!onImpactStep && !alreadyThere && <DiffTable rows={changeRows(code, current, target)} />}
        {!onImpactStep && !alreadyThere && FEATURE_CATALOG[code].paymentMethod && target.enabled && (
          <Notice tone="accent">Esto lo habilita para el instituto. El Director decide si lo prende.</Notice>
        )}
        {!onImpactStep && (
          <div className="flex flex-col gap-1.5">
            <label htmlFor="feature-change-reason" className="text-size-13 font-medium text-ink-soft">Motivo</label>
            <Textarea
              id="feature-change-reason"
              value={reason}
              onChange={(event) => setReason(event.target.value)}
              maxLength={REASON_MAX}
              rows={3}
              aria-describedby="feature-change-reason-help"
            />
            <div id="feature-change-reason-help" className="flex justify-between text-size-12 text-ink-faint">
              <span>Entre {REASON_MIN} y {REASON_MAX} caracteres. Queda en el historial.</span>
              <span>{reason.length}/{REASON_MAX}</span>
            </div>
          </div>
        )}
        {failure && <div role="alert" className="text-size-14 font-semibold text-danger">{failure}</div>}
      </div>
    </ConfirmActionDialog>
  );
}
