import { Navigate, useLocation, useParams } from 'react-router-dom';
import { ChevronLeft } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { usePaymentReturn } from '@/hooks/usePaymentReturn';
import { AlumnoPagarOnline } from '@/features/billing/pages/AlumnoPagarOnline';
import { AlumnoPagarSeleccion } from '@/features/billing/pages/AlumnoPagarSeleccion';
import { AlumnoPagarTransferencia } from '@/features/billing/pages/AlumnoPagarTransferencia';

const STEP_CONTENT = {
  seleccion: AlumnoPagarSeleccion,
  transferencia: AlumnoPagarTransferencia,
  online: AlumnoPagarOnline,
};

export function AlumnoPagar() {
  const { invoiceId, paymentStep } = useParams();
  const { state } = useLocation();
  const { originLabel, goToOrigin } = usePaymentReturn();
  const StepContent = STEP_CONTENT[paymentStep];

  if (!StepContent) {
    return <Navigate to={`/alumno/pagos/${invoiceId}/seleccion`} state={state} replace />;
  }

  return (
    <PageContainer className="max-w-lg">
      <Button variant="subtle" size="inline" type="button" onClick={goToOrigin} className="min-h-11 flex items-center gap-1.5 text-sm">
        <ChevronLeft size={16} />
        {originLabel}
      </Button>
      <h1 className="text-xl font-bold">Pagar cuota</h1>
      <StepContent />
    </PageContainer>
  );
}
