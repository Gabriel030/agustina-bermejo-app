import { Stepper } from '@/components/Stepper';
import { InvoiceSummary } from '@/features/billing/components/InvoiceSummary';
import { usePriceBreakdown } from '@/hooks/useBilling';
import { CARD_STEPS } from '@/features/billing/paymentSteps';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { CheckCircle, XCircle, Clock, ArrowLeft, Info } from 'lucide-react';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';

const STATUS_CONFIG = {
  success: {
    icon: CheckCircle,
    title: 'Mercado Pago informó el pago',
    message: 'La cuota se actualiza en breve. No hace falta que pagues de nuevo.',
    colorClass: 'text-primary',
    summary: { eyebrow: 'Tu pago', totalLabel: 'Importe informado' },
  },
  failure: {
    icon: XCircle,
    title: 'El pago no se completó',
    message: 'Podés intentarlo de nuevo o usar otro medio de pago.',
    colorClass: 'text-danger',
    summary: {},
  },
  pending: {
    icon: Clock,
    title: 'Pago pendiente',
    message: 'Mercado Pago todavía lo está procesando. Te avisamos cuando se confirme.',
    colorClass: 'text-warning',
    summary: { eyebrow: 'Tu pago', totalLabel: 'Importe en proceso' },
  },
  unknown: {
    icon: Info,
    title: 'No encontramos un pago en curso',
    message: 'Revisá el estado de tus cuotas en Mis pagos.',
    colorClass: 'text-ink-faint',
  },
};

export function AlumnoPagoEstado() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const rawStatus = params.get('status');
  const status = ['success', 'failure', 'pending'].includes(rawStatus) ? rawStatus : 'unknown';
  const invoiceId = params.get('invoiceId');

  const config = STATUS_CONFIG[status];
  const Icon = config.icon;
  const summaryInvoiceId = config.summary ? invoiceId : null;
  const { data: breakdown } = usePriceBreakdown(summaryInvoiceId);

  return (
    <PageContainer className="max-w-lg">
      <h1 className="text-xl font-bold">Pagar cuota</h1>
      {summaryInvoiceId && breakdown && <InvoiceSummary breakdown={breakdown} {...config.summary} />}
      {config.summary && <Stepper pasos={CARD_STEPS} pasoActual="confirmacion" pasosVisitados={['medio', 'pago', 'confirmacion']} />}
      <Card className="flex flex-col items-center gap-6 p-10 text-center">
        <Icon size={56} className={config.colorClass} />
        <div>
          <p className="text-xl font-bold">{config.title}</p>
          <p className="mt-2 text-sm text-ink-faint">{config.message}</p>
        </div>

        <div className="flex flex-col gap-3 w-full">
          <Button variant="primary" onClick={() => navigate('/alumno/pagos')} className="min-h-11 flex items-center gap-2">
            <ArrowLeft size={16} />
            Volver a Mis pagos
          </Button>

          {status === 'failure' && invoiceId && (
            <Button
              variant="outline"
              size="lg"
              type="button"
              onClick={() => navigate(`/alumno/pagos/${invoiceId}/seleccion`)}
              className="min-h-11 px-6 font-semibold text-ink hover:border-primary hover:text-primary">
              Intentar de nuevo
            </Button>
          )}
        </div>
      </Card>
    </PageContainer>
  );
}
