import { Button } from '@/components/ui/button';
import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { Banknote, CreditCard, ChevronLeft } from 'lucide-react';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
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
import { usePaymentConfig, usePriceBreakdown } from '@/hooks/useBilling';

const PAYABLE_STATUSES = ['PENDING', 'OVERDUE'];

function CardPaymentOption({ enabled, blocked, onSelect }) {
  const content = (
    <Card interactive={enabled} className={cn('flex items-start gap-4 p-5', enabled ? 'hover:shadow-md' : 'cursor-default')}>
      <div
        className={cn(
          'mt-0.5 flex h-10 w-10 shrink-0 items-center justify-center rounded-card',
          enabled ? 'bg-primary text-on-accent' : 'bg-neutral-bg text-ink-faint',
        )}
      >
        <CreditCard size={20} />
      </div>
      <div className="flex flex-col gap-1">
        <div className="flex flex-wrap items-center gap-2">
          <p className={cn('font-semibold', !enabled && 'text-ink-soft')}>Pagar con tarjeta</p>
          {!enabled && <StatusPill tone="neutral">Próximamente</StatusPill>}
        </div>
        <p className="text-sm text-ink-faint">
          {enabled
            ? 'Pagá con tarjeta de crédito o débito a través de Mercado Pago. Podés elegir cuotas.'
            : 'El pago con tarjeta de crédito o débito todavía no está disponible. Por ahora podés pagar por transferencia bancaria y subir tu comprobante.'}
        </p>
      </div>
    </Card>
  );

  if (!enabled) {
    return <div aria-disabled="true">{content}</div>;
  }
  return (
    <Button type="button" variant="row" size="row" onClick={onSelect} disabled={blocked} className="min-h-11 p-0 hover:bg-transparent active:translate-y-0">
      {content}
    </Button>
  );
}

export function AlumnoPagarSeleccion() {
  const { invoiceId } = useParams();
  const { originLabel, goToOrigin, goTo } = usePaymentReturn();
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

  function choose(path) {
    if (!acceptancePending) {
      goTo(path);
      return;
    }
    acceptTerms.mutate(terms.data.version, { onSuccess: () => goTo(path) });
  }

  const tieneTransferencia = Boolean(config?.bankCbu || config?.bankAlias);
  const tieneMp = config?.mpEnabled === true;

  return (
    <PageContainer className="max-w-lg">
      <Button
        variant="subtle"
        size="inline"
        type="button"
        onClick={goToOrigin}
        className="min-h-11 flex items-center gap-1.5 text-sm"
        >
        <ChevronLeft size={16} />
        {originLabel}
      </Button>

      <h1 className="text-xl font-bold">¿Cómo querés pagar?</h1>

      {loadingBreakdown && <Skeleton className="h-32" />}
      {breakdownFailed && (
        <LoadErrorState error={breakdownError} onRetry={refetchBreakdown} resource="la cuota" />
      )}
      {breakdown && <InvoiceSummary breakdown={breakdown} />}

      {settled && (
        <Card className="p-6 text-center text-sm text-ink-soft">
          Esta cuota ya está saldada. No tenés que pagar nada más.
        </Card>
      )}

      {payable && loadingOptions && <Skeleton className="h-24" />}

      {payable && !loadingOptions && configFailed && (
        <LoadErrorState error={configError} onRetry={refetchConfig} resource="los medios de pago" />
      )}

      {payable && !loadingOptions && !configFailed && terms.isError && (
        <LoadErrorState error={terms.error} onRetry={terms.refetch} resource="las condiciones del curso" />
      )}

      {payable && !loadingOptions && !optionsFailed && (
        <div className="flex flex-col gap-4">
          {acceptancePending && <CourseUpfrontTermsRow terms={terms.data} checked={checked} onCheckedChange={setChecked} />}
          {acceptTerms.isError && (
            <p role="alert" className="text-sm text-danger">
              No pudimos registrar tu aceptación. Probá de nuevo.
            </p>
          )}

          {tieneTransferencia && (
            <Button
              type="button"
              variant="row"
              size="row"
              onClick={() => choose(`/alumno/pagos/${invoiceId}/transferencia`)}
              disabled={blocked}
              className="min-h-11 p-0 hover:bg-transparent active:translate-y-0"
            >
              <Card className="flex items-start gap-4 p-5 transition-shadow hover:shadow-md">
                <div className="mt-0.5 flex h-10 w-10 shrink-0 items-center justify-center rounded-card bg-primary text-on-accent">
                  <Banknote size={20} />
                </div>
                <div>
                  <p className="font-semibold">Transferencia bancaria</p>
                  <p className="mt-0.5 text-sm text-ink-faint">
                    Transferí el importe a nuestra cuenta y subí tu comprobante para confirmación.
                  </p>
                </div>
              </Card>
            </Button>
          )}

          {!tieneTransferencia && (
            <EmptyState
              title="No hay medios de pago disponibles"
              description="Todavía no están configurados los datos para pagar esta cuota. Contactate con administración para coordinar el pago."
            />
          )}

          <CardPaymentOption
            enabled={tieneMp}
            blocked={blocked}
            onSelect={() => choose(`/alumno/pagos/${invoiceId}/online`)}
          />
        </div>
      )}
    </PageContainer>
  );
}
