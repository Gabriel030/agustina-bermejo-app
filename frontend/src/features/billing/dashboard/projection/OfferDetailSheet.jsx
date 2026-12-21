import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { StackedBarChart } from '@/components/charts';
import { useForecast } from '@/features/billing/hooks/useForecast';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { formatMoney } from '@/lib/utils';
import { LAYER_SERIES, OFFER_TYPE_LABELS, hasAnyAmount, layerRowsOf, offerScopeOf } from './forecastView';

function OfferForecast({ offer, currency, assumptions, compact }) {
  const forecastQuery = useForecast({ currency, ...offerScopeOf(offer) }, assumptions);
  const forecast = forecastQuery.data;
  const rows = forecast ? layerRowsOf(forecast) : [];
  return (
    <div className="flex flex-col gap-4">
      <p className="text-sm text-ink-soft">
        Total a {rows.length || 12} meses: <span className="font-semibold text-ink">{forecast ? formatMoney(forecast.total) : '…'}</span>
      </p>
      <StackedBarChart
        title="Ingresos por mes"
        subtitle="Solo esta oferta, con los mismos supuestos"
        toggleableLegend
        defaultTable={compact}
        ariaLabel={`Ingresos por mes de ${offer.name}`}
        data={hasAnyAmount(rows) ? rows : []}
        series={LAYER_SERIES}
        unit="money"
        currency={forecast?.currency}
        categoryLabel="Mes"
        loading={forecastQuery.isLoading}
        error={forecastQuery.isError}
        onRetry={() => forecastQuery.refetch()}
        emptyTitle="No hay ingresos para proyectar"
        emptyDescription="Esta oferta no tiene cobros, facturas pendientes ni cuotas por emitir."
      />
    </div>
  );
}

export function OfferDetailSheet({ offer, currency, assumptions, onClose }) {
  const compact = useMediaQuery('(max-width: 639px)');
  return (
    <Sheet open={Boolean(offer)} onOpenChange={(open) => !open && onClose()}>
      <SheetContent side={compact ? 'bottom' : 'right'} className="w-full overflow-y-auto sm:max-w-xl">
        {offer && (
          <>
            <SheetHeader>
              <SheetTitle>{offer.name}</SheetTitle>
              <SheetDescription>{OFFER_TYPE_LABELS[offer.offerType]}</SheetDescription>
            </SheetHeader>
            <div className="px-4 pb-4">
              <OfferForecast offer={offer} currency={currency} assumptions={assumptions} compact={compact} />
            </div>
          </>
        )}
      </SheetContent>
    </Sheet>
  );
}
