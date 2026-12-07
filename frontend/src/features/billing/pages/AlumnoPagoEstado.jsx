import { useNavigate, useSearchParams } from 'react-router-dom';
import { CheckCircle, XCircle, Clock, ArrowLeft, Info } from 'lucide-react';
import { GlassCard } from '@/components/GlassCard';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';

const STATUS_CONFIG = {
  success: {
    icon: CheckCircle,
    title: 'Pago realizado',
    message: 'Tu pago fue procesado correctamente por Mercado Pago. El estado de tu factura se actualizará en breve.',
    colorClass: 'text-success',
  },
  failure: {
    icon: XCircle,
    title: 'Pago fallido',
    message: 'El pago no pudo completarse. Podés intentarlo nuevamente o usar otro método de pago.',
    colorClass: 'text-danger',
  },
  pending: {
    icon: Clock,
    title: 'Pago pendiente',
    message: 'Tu pago está siendo procesado por Mercado Pago. Te notificaremos cuando se confirme.',
    colorClass: 'text-warning',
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

  return (
    <PageContainer className="max-w-lg">
      <GlassCard className="flex flex-col items-center gap-6 p-10 text-center">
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
              Intentar con otro método de pago
            </Button>
          )}
        </div>
      </GlassCard>
    </PageContainer>
  );
}
