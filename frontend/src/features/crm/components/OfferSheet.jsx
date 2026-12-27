import { Info, Lock, TriangleAlert, XCircle, Clock } from 'lucide-react';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { CrmNotice } from '@/features/crm/components/CrmNotice';
import { useDiscountOffer } from '@/features/crm/hooks/useDiscountOffers';
import {
  OFFER_CATEGORY_LABEL,
  OFFER_STATUS_LABEL,
  OFFER_STATUS_TONE,
  isOpenOffer,
  offerStudentName,
  offerTargetName,
  offerTerms,
  offerTimeline,
} from '@/features/crm/lib/offer';
import { formatMoney } from '@/lib/utils';

const SELF_APPROVAL_NOTE = 'No podés decidir una oferta que pediste vos.';

function OfferMessages({ offer }) {
  return (
    <>
      {offer.status === 'GRANT_FAILED' && (
        <CrmNotice icon={XCircle} tone="warning">
          <span><b>No se pudo otorgar el descuento.</b> {offer.grantFailureMessage} La reserva sigue en el presupuesto y quedó un aviso en Mis tareas. Se resuelve en Facturación.</span>
        </CrmNotice>
      )}
      {offer.status === 'AWAITING_AUTHORIZATION' && (
        <CrmNotice icon={Clock}>
          <span><b>Esperando autorización en Facturación.</b> Se otorga apenas la autoricen.</span>
        </CrmNotice>
      )}
      {offer.reservedAsException && (
        <CrmNotice icon={TriangleAlert} tone="warning">
          <span><b>Aprobada como excepción.</b> {offer.decisionReason}</span>
        </CrmNotice>
      )}
      {offer.status === 'REQUESTED' && offer.overBudget && (
        <CrmNotice icon={TriangleAlert} tone="warning">
          <span><b>Fuera del tope.</b> Solo se puede aprobar como excepción, con motivo.</span>
        </CrmNotice>
      )}
      {offer.status === 'REJECTED' && (
        <CrmNotice icon={Info}>
          <span><b>Motivo del rechazo.</b> {offer.decisionReason}</span>
        </CrmNotice>
      )}
      {offer.status === 'EXPIRED' && (
        <CrmNotice icon={Info}>
          <span><b>Venció sin inscripción.</b> La reserva se liberó.</span>
        </CrmNotice>
      )}
      {offer.status === 'CANCELLED' && (
        <CrmNotice icon={Info}>
          <span><b>Se canceló.</b> {offer.decisionReason} La reserva se liberó.</span>
        </CrmNotice>
      )}
    </>
  );
}

function Timeline({ offer }) {
  return (
    <ol className="flex flex-col gap-3">
      {offerTimeline(offer).map((step) => (
        <li key={step.key} className="flex flex-col gap-0.5 border-l-2 border-border pl-3">
          <b className="text-size-13 text-ink">{step.title}</b>
          <span className="text-size-12 text-ink-soft">{step.date ? new Date(`${step.date}T00:00:00`).toLocaleDateString('es-AR', { day: 'numeric', month: 'short', year: 'numeric' }) : step.note}</span>
          {step.date && step.note && <span className="text-size-12 text-ink-soft">{step.note}</span>}
        </li>
      ))}
    </ol>
  );
}

function SheetActions({ offer, access, onDecide }) {
  if (offer.status !== 'REQUESTED') return null;
  const ownRequest = offer.requestedByPersonId === access.currentPersonId;
  const needsException = offer.overBudget;
  const allowed = needsException ? access.canApproveException : access.canApprove;
  if (!access.canApprove) {
    return (
      <SheetFooter>
        <Button type="button" disabled aria-disabled="true" className="min-h-11"><Lock aria-hidden="true" />Aprobar</Button>
        <span className="text-size-12 text-ink-soft">Solo Dirección aprueba o rechaza.</span>
      </SheetFooter>
    );
  }
  if (ownRequest) {
    return (
      <SheetFooter>
        <span className="flex items-center gap-2 text-size-13 text-ink-soft"><Lock aria-hidden="true" className="size-3.5" />{SELF_APPROVAL_NOTE}</span>
      </SheetFooter>
    );
  }
  return (
    <SheetFooter className="max-md:flex-col-reverse md:flex-row md:justify-end">
      <Button type="button" variant="outline" className="min-h-11" onClick={() => onDecide('reject', offer)}>Rechazar</Button>
      <Button
        type="button"
        className="min-h-11 max-md:w-full"
        disabled={!allowed}
        onClick={() => onDecide(needsException ? 'exception' : 'approve', offer)}
      >
        {needsException ? 'Aprobar como excepción' : 'Aprobar'}
      </Button>
    </SheetFooter>
  );
}

function SheetBody({ offer, programs, courses }) {
  return (
    <div className="flex flex-col gap-5 overflow-y-auto p-4">
      <OfferMessages offer={offer} />
      <section className="flex flex-col gap-1">
        <h3 className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Descuento</h3>
        <b className="text-size-14 text-ink">{offer.discountName} {offerTerms(offer)}</b>
        <span className="text-size-13 text-ink-soft">{offerTargetName(offer, programs, courses)}</span>
      </section>
      <section className="flex flex-col gap-1">
        <h3 className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Costo y presupuesto</h3>
        <span className="font-heading text-size-22 font-bold text-ink">{formatMoney(offer.estimatedCost)}</span>
        <span className="text-size-13 text-ink-soft">{OFFER_CATEGORY_LABEL}</span>
        {isOpenOffer(offer) && (
          <span className="text-size-13 text-ink-soft">
            Saldo de la categoría: {offer.categoryBalance ? formatMoney(offer.categoryBalance) : 'Saldo no disponible'}
          </span>
        )}
      </section>
      <section className="flex flex-col gap-2">
        <h3 className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Recorrido</h3>
        <Timeline offer={offer} />
      </section>
    </div>
  );
}

export function OfferSheet({ offerId, programs, courses, access, onClose, onDecide }) {
  const detail = useDiscountOffer(offerId);
  const offer = detail.data;
  return (
    <Sheet open={Boolean(offerId)} onOpenChange={(open) => !open && onClose()}>
      <SheetContent className="w-full gap-0 p-0 sm:max-w-md">
        <SheetHeader className="border-b border-border">
          <SheetTitle>{offer ? offerStudentName(offer) : 'Oferta'}</SheetTitle>
          <SheetDescription asChild>
            <div>{offer && <StatusPill tone={OFFER_STATUS_TONE[offer.status]}>{OFFER_STATUS_LABEL[offer.status]}</StatusPill>}</div>
          </SheetDescription>
        </SheetHeader>
        {detail.isLoading && <div className="p-4"><Skeleton className="h-40 w-full" /></div>}
        {detail.isError && <div className="p-4"><LoadErrorState bare error={detail.error} onRetry={detail.refetch} resource="la oferta" /></div>}
        {offer && <SheetBody offer={offer} programs={programs} courses={courses} />}
        {offer && <SheetActions offer={offer} access={access} onDecide={onDecide} />}
      </SheetContent>
    </Sheet>
  );
}
