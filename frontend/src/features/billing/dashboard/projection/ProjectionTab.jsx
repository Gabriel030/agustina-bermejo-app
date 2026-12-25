import { useState } from 'react';
import { Camera, CalendarClock, CircleDollarSign, Info, LogOut, SlidersHorizontal, TrendingUp, X } from 'lucide-react';
import { InfoTip } from '@/components/InfoTip';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { StatCard } from '@/components/StatCard';
import { StackedBarChart, TrendBarChart } from '@/components/charts';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { FORECAST_MONTHS, useForecast } from '@/features/billing/hooks/useForecast';
import { useForecastSnapshots, useSaveForecastSnapshot } from '@/features/billing/hooks/useForecastSnapshots';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { DOMAIN_ERROR_MESSAGES } from '@/api/domainErrorMessages';
import { formatDate } from '@/lib/billing';
import { formatMoney, moneyValue } from '@/lib/utils';
import { formatLongMonth, formatShortMonth } from '../dashboardMetrics';
import { AssumptionsSheet } from './AssumptionsSheet';
import { ForecastHistory } from './ForecastHistory';
import { OfferRanking } from './OfferRanking';
import { LAYER_SERIES, POSSIBLE_SERIES, endingsOf, hasAnyAmount, increaseSentence, layerRowsOf, layerTotal, offerScopeOf, possibleRowsOf, presetAssumptions, scenarioLabel } from './forecastView';

const SAVE_PERMISSION = 'billing.save_forecast_snapshot';
const SAVE_ERROR = 'No pudimos guardar la foto. Probá de nuevo.';
const GRID = 'grid grid-cols-1 gap-3 sm:grid-cols-3 sm:gap-4';
const PROJECTED_TIP = 'Cobrado + emitido pendiente + proyectado por plan de cuotas, en el mes en que se espera cobrar. No incluye a los posibles.';
const ENDINGS_TIP = 'Alumnos que egresan o terminan el curso dentro de los 12 meses: desde ese mes ya no se les cobra.';
const POSSIBLE_ROW_HEIGHT = 44;
const VALUE_LABEL_ROOM = 1.25;

function Amount({ loading, money }) {
  return <div className="font-heading text-base font-bold sm:text-2xl">{loading ? '…' : formatMoney(money)}</div>;
}

function ForecastHeader({ forecast, assumptions, onEdit, onSave, saving }) {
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
      {onSave && (
        <Button type="button" onClick={onSave} disabled={saving || !forecast}>
          <Camera aria-hidden="true" />
          Guardar foto del mes
        </Button>
      )}
    </div>
  );
}

function KpiLabel({ text, tip }) {
  return (
    <span className="inline-flex items-center gap-1">
      {text}
      <InfoTip label={`Qué significa ${text}`}>{tip}</InfoTip>
    </span>
  );
}

function ForecastCards({ forecast, loading }) {
  const currency = forecast?.currency;
  const total = (layer) => (forecast ? layerTotal(forecast.layers[layer], currency) : null);
  const paid = total('paid');
  const issued = total('issued');
  const collectedAndIssued = forecast ? layerTotal([...forecast.layers.paid, ...forecast.layers.issued], currency) : null;
  const ending = forecast ? endingsOf(forecast.endings) : null;
  return (
    <div className={GRID}>
      <StatCard label={<KpiLabel text={`Proyectado ${FORECAST_MONTHS} meses`} tip={PROJECTED_TIP} />} icon={TrendingUp}>
        <Amount loading={loading} money={forecast?.total} />
      </StatCard>
      <StatCard
        label="Cobrado y emitido"
        icon={CircleDollarSign}
        hint={forecast ? `Cobrado ${formatMoney(paid)} · pendiente ${formatMoney(issued)}` : undefined}
      >
        <Amount loading={loading} money={collectedAndIssued} />
      </StatCard>
      <StatCard label={<KpiLabel text="Dejan de pagar" tip={ENDINGS_TIP} />} icon={LogOut} hint={ending?.caption ?? undefined}>
        <div className="font-heading text-base font-bold sm:text-2xl">
          {loading || !ending ? '…' : ending.value}
          {!loading && ending?.unit && <span className="ml-1 text-base font-semibold text-ink-soft">{ending.unit}</span>}
        </div>
      </StatCard>
    </div>
  );
}

export function ProjectionTab({ filters }) {
  const [assumptions, setAssumptions] = useState(() => presetAssumptions('base'));
  const [editing, setEditing] = useState(false);
  const [selectedOffer, setSelectedOffer] = useState(null);
  const { permissionCodes } = useMyPermissions();
  const canSave = Boolean(permissionCodes?.has(SAVE_PERMISSION));
  const saveSnapshot = useSaveForecastSnapshot();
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
  const snapshotsQuery = useForecastSnapshots({ currency: filters.currency, enabled: !filters.currencyPending });
  const chartQuery = selectedOffer ? offerQuery : forecastQuery;

  if (forecastQuery.isError && !forecast) {
    return <LoadErrorState error={forecastQuery.error} onRetry={() => forecastQuery.refetch()} resource="la proyección" />;
  }

  const loading = forecastQuery.isLoading || filters.currencyPending;
  const chartForecast = chartQuery.data;
  const layerRows = chartForecast ? layerRowsOf(chartForecast) : [];
  const possibleRows = forecast ? possibleRowsOf(forecast) : [];
  const possibleMax = Math.max(0, ...possibleRows.map((row) => moneyValue(row.total)));
const save = () => {
  saveSnapshot.mutate(
    {
      currency: forecast.currency,
      programId: filters.programId ?? null,
      courseId: filters.courseId ?? null,
      moraPercent: forecast.assumptions.moraPercent,
      dropPercent: forecast.assumptions.dropPercent,
      scheduledIncreases: forecast.assumptions.scheduledIncreases,
    },
    {
      onSuccess: (snapshot) => toast.success(`Foto del mes guardada: ${formatShortMonth(snapshot.cutoffDate.slice(0, 7))}, escenario ${scenarioLabel(assumptions)}`),
      onError: (error) => toast.error(DOMAIN_ERROR_MESSAGES[error?.code] ?? error?.message ?? SAVE_ERROR),
    },
  );
};
const apply = (next) => {
    setAssumptions(next);
    setEditing(false);
  };

  return (
    <div className="flex flex-col gap-6">
      <ForecastHeader forecast={forecast} assumptions={assumptions} onEdit={() => setEditing(true)} onSave={canSave ? save : undefined} saving={saveSnapshot.isPending} />
      <ForecastCards forecast={forecast} loading={loading} />
      {forecast?.ceiling && (
        <Notice tone="accent" icon={Info} title="Es un techo.">
          Con mora y bajas en 0 % se asume que todo lo emitido se cobra y nadie abandona. {increaseSentence(forecast.assumptions)} Podés cambiarlo en «Supuestos».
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
<ForecastHistory
  snapshots={snapshotsQuery.data?.items}
  currency={forecast?.currency}
  loading={snapshotsQuery.isLoading || loading}
  error={snapshotsQuery.isError}
  onRetry={() => snapshotsQuery.refetch()}
/>
<AssumptionsSheet open={editing} onOpenChange={setEditing} assumptions={assumptions} onApply={apply} />
    </div>
  );
}
