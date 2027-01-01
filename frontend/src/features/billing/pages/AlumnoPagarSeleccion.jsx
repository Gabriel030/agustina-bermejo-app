import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Stepper } from '@/components/Stepper';
import { CARD_STEPS, TRANSFER_STEPS } from '@/features/billing/paymentSteps';
import { latestReceiptCovering } from '@/lib/bankTransferReceipt';
import { Button } from '@/components/ui/button';
import { useState } from 'react';
import { Navigate, useLocation, useParams, useSearchParams } from 'react-router-dom';
import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { cn } from '@/lib/utils';
import { usePaymentReturn } from '@/hooks/usePaymentReturn';
import { CourseUpfrontTermsRow } from '@/features/billing/course-upfront/CourseUpfrontTermsRow';
import {
  isAcceptancePending,
  useAcceptCourseUpfrontTerms,
  useCourseUpfrontTerms,
} from '@/features/billing/course-upfront/useCourseUpfrontTerms';
import { InvoiceSummary } from '@/features/billing/components/InvoiceSummary';
import { useMisComprobantes, usePaymentConfig, usePriceBreakdown } from '@/hooks/useBilling';

const PAYABLE_STATUSES = ['PENDING', 'OVERDUE'];

function MethodOption({ id, value, title, description, selected, disabled = false, badge = null }) {
  return (
    <Label
      htmlFor={id}
      className={cn(
        'flex min-h-11 items-start gap-3 rounded-card border p-4 font-normal',
        selected ? 'border-primary bg-accent-soft' : 'border-border bg-surface',
        disabled ? 'cursor-default text-ink-faint' : 'cursor-pointer',
      )}
    >
      <RadioGroupItem id={id} value={value} disabled={disabled} className="mt-0.5" />
      <span className="flex flex-col gap-1">
        <span className="flex flex-wrap items-center gap-2">
          <span className="text-sm font-semibold">{title}</span>
          {badge}
        </span>
        <span className="text-sm text-ink-faint">{description}</span>
      </span>
    </Label>
  );
}

export function AlumnoPagarSeleccion() {
  const { invoiceId } = useParams();
  const { originLabel, goToOrigin, goTo } = usePaymentReturn();
  const { state } = useLocation();
  const [params] = useSearchParams();
  const { data: receipts } = useMisComprobantes();
  const [chosenMethod, setChosenMethod] = useState(null);
  const { data: config, isLoading: loadingConfig, isError: configFailed, error: configError, refetch: refetchConfig } = usePaymentConfig();
  const {
    data: breakdown,
    isLoading: loadingBreakdown,
    isError: breakdownFailed,
    error: breakdownError,
    refetch: refetchBreakdown,
  } = usePriceBreakdown(invoiceId);
  const payable = !breakdownFailed && (!breakdown || PAYABLE_STATUSES.includes(breakdown.status));
  const settled = !breakdownFailed && !payable;
  const terms = useCourseUpfrontTerms(invoiceId);
  const acceptTerms = useAcceptCourseUpfrontTerms(invoiceId);
  const [checked, setChecked] = useState(false);
  const acceptancePending = isAcceptancePending(terms.data);
  const blocked = acceptancePending && (!checked || acceptTerms.isPending);
  const loadingOptions = loadingConfig || terms.isPending;
  const optionsFailed = configFailed || terms.isError;

  const hasBankData = Boolean(config?.bankCbu || config?.bankAlias);
  const cardEnabled = config?.mpEnabled === true;
  const hasMethods = hasBankData || cardEnabled;
  const method = chosenMethod ?? (hasBankData ? 'transferencia' : 'online');
  const steps = method === 'online' ? CARD_STEPS : TRANSFER_STEPS;
  const receiptStatus = latestReceiptCovering(receipts, Number(invoiceId))?.status;

  if (payable && !params.has('elegir') && ['PENDING_REVIEW', 'REJECTED'].includes(receiptStatus)) {
    return <Navigate to={`/alumno/pagos/${invoiceId}/transferencia`} state={state} replace />;
  }

  function proceed() {
    const path = `/alumno/pagos/${invoiceId}/${method}`;
    if (!acceptancePending) {
      goTo(path);
      return;
    }
    acceptTerms.mutate(terms.data.version, { onSuccess: () => goTo(path) });
  }

  return (
    <>
      {loadingBreakdown && <Skeleton className="h-32" />}
      {breakdownFailed && (
        <LoadErrorState error={breakdownError} onRetry={refetchBreakdown} resource="la cuota" />
      )}
      {breakdown && <InvoiceSummary breakdown={breakdown} />}

      {settled && (
        <>
          <Card className="p-6 text-center text-sm text-ink-soft">
            Esta cuota ya está saldada. No tenés que pagar nada más.
          </Card>
          <Button className="min-h-11" variant="outline" onClick={goToOrigin}>
            {originLabel}
          </Button>
        </>
      )}

      {payable && loadingOptions && <Skeleton className="h-24" />}

      {payable && !loadingOptions && configFailed && (
        <LoadErrorState error={configError} onRetry={refetchConfig} resource="los medios de pago" />
      )}

      {payable && !loadingOptions && !configFailed && terms.isError && (
        <LoadErrorState error={terms.error} onRetry={terms.refetch} resource="las condiciones del curso" />
      )}

      {payable && !loadingOptions && !optionsFailed && !hasMethods && (
        <EmptyState
          title="No hay medios de pago disponibles"
          description="Todavía no están configurados los datos para pagar esta cuota. Contactate con administración para coordinar el pago."
        />
      )}

      {payable && !loadingOptions && !optionsFailed && hasMethods && (
        <div className="flex flex-col gap-4">
          <Stepper pasos={steps} pasoActual="medio" pasosVisitados={['medio']} />
          {acceptancePending && <CourseUpfrontTermsRow terms={terms.data} checked={checked} onCheckedChange={setChecked} />}
          {acceptTerms.isError && (
            <p role="alert" className="text-sm text-danger">
              No pudimos registrar tu aceptación. Probá de nuevo.
            </p>
          )}

          <RadioGroup value={method} onValueChange={setChosenMethod} aria-label="Medio de pago" className="flex flex-col gap-3">
            {hasBankData && (
              <MethodOption
                id="payment-method-transfer"
                value="transferencia"
                title="Transferencia bancaria"
                description="Transferís a nuestra cuenta y subís el comprobante."
                selected={method === 'transferencia'}
              />
            )}
            <MethodOption
              id="payment-method-card"
              value="online"
              title="Tarjeta, con Mercado Pago"
              description={cardEnabled ? 'Crédito o débito. Podés elegir cuotas.' : 'Todavía no está disponible.'}
              selected={method === 'online'}
              disabled={!cardEnabled}
              badge={!cardEnabled && <StatusPill tone="neutral">Próximamente</StatusPill>}
            />
          </RadioGroup>

          <Button className="min-h-11" variant="primary" onClick={proceed} disabled={blocked} aria-describedby={blocked ? 'payment-blocked' : undefined}>
            Continuar
          </Button>
          {acceptancePending && !checked && (
            <p id="payment-blocked" className="text-sm text-ink-faint">
              Aceptá las condiciones para continuar.
            </p>
          )}
        </div>
      )}
    </>
  );
}
