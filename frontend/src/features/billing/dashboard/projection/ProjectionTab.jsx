import { useState } from 'react';
import { CalendarClock, CircleDollarSign, FileClock, Info, Sigma, SlidersHorizontal, TrendingUp, X } from 'lucide-react';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { StatCard } from '@/components/StatCard';
import { StackedBarChart, TrendBarChart } from '@/components/charts';
import { Button } from '@/components/ui/button';
import { CEILING_ASSUMPTIONS, FORECAST_MONTHS, useForecast } from '@/features/billing/hooks/useForecast';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { formatDate } from '@/lib/billing';
import { formatMoney, moneyValue } from '@/lib/utils';
import { formatLongMonth } from '../dashboardMetrics';
import { AssumptionsSheet } from './AssumptionsSheet';
import { OfferRanking } from './OfferRanking';
import { LAYER_SERIES, POSSIBLE_SERIES, hasAnyAmount, layerRowsOf, layerTotal, offerScopeOf, possibleRowsOf, scenarioLabel } from './forecastView';

const GRID = 'grid grid-cols-2 gap-3 sm:gap-4 xl:grid-cols-4';
const POSSIBLE_ROW_HEIGHT = 44;
const VALUE_LABEL_ROOM = 1.25;

function Amount({ loading, money }) {
  return <div className="font-heading text-base font-bold sm:text-2xl">{loading ? '…' : formatMoney(money)}</div>;
}

function ForecastHeader({ forecast, assumptions, onEdit }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3">
      <p className="flex flex-wrap items-center gap-x-2 gap-y-1 text-sm text-ink-soft">
        <CalendarClock aria-hidden="true" className="size-4" />
        {forecast ? <span>Corte al {formatDate(forecast.cutoffDate)}</span> : <span>Calculando…</span>}
        {forecast?.partialMonth && <span>· {formatLongMonth(forecast.partialMonth)} todavía está en curso</span>}
        <span>· Escenario: {scenarioLabel(assumptions)}</span>
      </p>
      <Button type="button" variant="outline" onClick={onEdit}>
        <SlidersHorizontal aria-hidden="true" />
        Supuestos
      </Button>
    </div>
  );
}

function ForecastCards({ forecast, loading }) {
  const currency = forecast?.currency;
  const total = (layer) => (forecast ? layerTotal(forecast.layers[layer], currency) : null);
  return (
    <div className={GRID}>
      <StatCard label="Cobrado" icon={CircleDollarSign} hint="Pagos imputados en el período">
        <Amount loading={loading} money={total('paid')} />
      </StatCard>
      <StatCard label="Emitido por cobrar" icon={FileClock} hint="Facturas emitidas sin pagar, por vencimiento">
        <Amount loading={loading} money={total('issued')} />
      </StatCard>
      <StatCard label="Proyectado" icon={TrendingUp} hint="Cuotas que faltan emitir, según el plan de cada alumno">
        <Amount loading={loading} money={total('projected')} />
      </StatCard>
      <StatCard label={`Total a ${FORECAST_MONTHS} meses`} icon={Sigma} hint="Cobrado, emitido y proyectado; sin los posibles">
        <Amount loading={loading} money={forecast?.total} />
      </StatCard>
    </div>
  );
}

export function ProjectionTab({ filters }) {
  const [assumptions, setAssumptions] = useState(CEILING_ASSUMPTIONS);
  const [editing, setEditing] = useState(false);
  const [selectedOffer, setSelectedOffer] = useState(null);
  const compact = useMediaQuery('(max-width: 639px)');
  const forecastQuery = useForecast(
    { currency: filters.currency, programId: filters.programId, courseId: filters.courseId, enabled: !filters.currencyPending },
    assumptions,
  );
  const forecast = forecastQuery.data;
  const offerQuery = useForecast(
    { currency: filters.currency, ...(selectedOffer ? offerScopeOf(selectedOffer) : {}), enabled: Boolean(selectedOffer) && !filters.currencyPending },
    assumptions,
  );
  const chartQuery = selectedOffer ? offerQuery : forecastQuery;

  if (forecastQuery.isError && !forecast) {
    return <LoadErrorState error={forecastQuery.error} onRetry={() => forecastQuery.refetch()} resource="la proyección" />;
  }

  const loading = forecastQuery.isLoading || filters.currencyPending;
  const chartForecast = chartQuery.data;
  const layerRows = chartForecast ? layerRowsOf(chartForecast) : [];
  const possibleRows = forecast ? possibleRowsOf(forecast) : [];
  const possibleMax = Math.max(0, ...possibleRows.map((row) => moneyValue(row.total)));
  const apply = (next) => {
    setAssumptions(next);
    setEditing(false);
  };

  return (
    <div className="flex flex-col gap-6">
      <ForecastHeader forecast={forecast} assumptions={assumptions} onEdit={() => setEditing(true)} />
      <ForecastCards forecast={forecast} loading={loading} />
      {forecast?.ceiling && (
        <Notice tone="accent" icon={Info} title="Es un techo.">
          Con mora y bajas en 0 % se supone que todos pagan a tiempo y nadie se da de baja. Ajustá los supuestos para ver un escenario más prudente.
        </Notice>
      )}
      {selectedOffer && (
        <div>
          <Button type="button" variant="outline" size="sm" onClick={() => setSelectedOffer(null)} aria-label={`Viendo: ${selectedOffer.name}. Volver al total`}>
            Viendo: {selectedOffer.name}
            <X aria-hidden="true" />
            Volver al total
          </Button>
        </div>
      )}
      <StackedBarChart
        title="Proyección de ingresos"
        subtitle="En base caja y en pesos nominales, sin ajustar por inflación: cada ingreso cuenta en el mes en que se cobra"
        toggleableLegend
        defaultTable={compact}
        ariaLabel={`Ingresos por mes${selectedOffer ? ` de ${selectedOffer.name}` : ''}: cobrado, emitido por cobrar y proyectado`}
        data={hasAnyAmount(layerRows) ? layerRows : []}
        series={LAYER_SERIES}
        unit="money"
        currency={forecast?.currency}
        categoryLabel="Mes"
        loading={loading || (Boolean(selectedOffer) && offerQuery.isLoading)}
        error={chartQuery.isError}
        onRetry={() => chartQuery.refetch()}
        emptyTitle="Todavía no hay datos para proyectar"
        emptyDescription="Cuando haya cuotas emitidas o alumnos activos con plan de cuotas, la proyección aparece acá."
      />
      <OfferRanking
        offers={forecast?.byOffer ?? []}
        loading={loading}
        error={forecastQuery.isError}
        onRetry={() => forecastQuery.refetch()}
        onSelect={setSelectedOffer}
      />
      <TrendBarChart
        title="Posibles"
        subtitle="Importe por etapa si todos se concretaran"
        info="Gente que todavía no pagó la matrícula: solicitudes sin matrícula paga. Importe = cuota × personas de cada etapa, si todos se concretaran."
        badge={<StatusPill tone="warning" dot>No suman al forecast</StatusPill>}
        orientation="horizontal"
        valueLabels
        domainMax={possibleMax * VALUE_LABEL_ROOM || undefined}
        data={possibleRows}
        series={POSSIBLE_SERIES}
        unit="money"
        currency={forecast?.currency}
        categoryLabel="Etapa"
        height={Math.max(possibleRows.length, 1) * POSSIBLE_ROW_HEIGHT + 24}
        loading={loading}
        error={forecastQuery.isError}
        onRetry={() => forecastQuery.refetch()}
        emptyTitle="Todavía no hay posibles"
        emptyDescription="Cuando haya solicitudes sin matrícula paga, aparecen acá."
        tableSeries={[{ key: 'people', label: 'Personas', unit: 'count' }]}
      />
      <AssumptionsSheet open={editing} onOpenChange={setEditing} assumptions={assumptions} onApply={apply} />
    </div>
  );
}
