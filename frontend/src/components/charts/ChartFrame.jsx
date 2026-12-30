import { useState } from 'react';
import { BarChart3, Table2 } from 'lucide-react';
import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { ChartDataTable } from './ChartDataTable';
import { InfoTip } from './InfoTip';

export function ChartFrame({
  defaultTable = false,
  title,
  subtitle,
  info,
  badge,
  ariaLabel,
  data,
  tableData,
  series,
  tableSeries,
  summary,
  unit,
  currency,
  categoryLabel,
  loading = false,
  error = false,
  onRetry,
  unavailableText,
  height = 280,
  emptyTitle = 'Sin datos para mostrar',
  emptyDescription,
  toggleWhenEmpty = false,
  className,
  onRowOpen,
  openLabel,
  children,
}) {
  const [showTable, setShowTable] = useState(defaultTable);
  const unavailable = !loading && !error && Boolean(unavailableText);
  const isEmpty = !loading && !error && !unavailable && (!data || data.length === 0);
  const hasContent = !loading && !error && !unavailable && !isEmpty;
  const canToggle = hasContent || (isEmpty && toggleWhenEmpty);
  const toggleLabel = showTable ? 'Ver como gráfico' : 'Ver como tabla';

  return (
    <Card className={`flex min-w-0 flex-col gap-3 p-5 ${className ?? ''}`}>
      <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between sm:gap-3">
        <div className="min-w-0">
          <div className="flex items-center gap-1.5">
            <h3 className="min-w-0 font-heading text-size-15 font-semibold text-ink">{title}</h3>
            {info && <InfoTip label={`Qué muestra ${title}`}>{info}</InfoTip>}
          </div>
          {subtitle && <p className="text-xs text-ink-soft">{subtitle}</p>}
        </div>
        <div className="flex flex-wrap items-center gap-2 sm:shrink-0 sm:flex-nowrap">
          {hasContent && badge}
          {canToggle && (
            <Button
              type="button"
              variant="ghost"
              size="sm"
              className="text-accent-ink hover:text-accent-ink pointer-coarse:min-h-11"
              aria-label={toggleLabel}
              onClick={() => setShowTable((current) => !current)}
            >
              {showTable ? <BarChart3 className="size-4" /> : <Table2 className="size-4" />}
              <span>{toggleLabel}</span>
            </Button>
          )}
        </div>
      </div>

      {loading && (
        <div data-testid="chart-skeleton" style={{ height }} className="w-full">
          <Skeleton className="h-full w-full" />
        </div>
      )}
      {error && (
        <EmptyState
          variant="error"
          title="No se pudo cargar"
          action={
            onRetry && (
              <Button type="button" variant="outline" size="sm" className="pointer-coarse:min-h-11" onClick={onRetry}>
                Reintentar
              </Button>
            )
          }
        />
      )}
      {unavailable && <EmptyState title={unavailableText} />}
      {isEmpty && showTable && toggleWhenEmpty && (
        <ChartDataTable data={tableData ?? []} series={tableSeries ?? series} unit={unit} currency={currency} categoryLabel={categoryLabel} />
      )}
      {isEmpty && <EmptyState title={emptyTitle} description={emptyDescription} />}
      {hasContent && summary && !showTable && summary}
      {hasContent && showTable && (
        <ChartDataTable
          data={tableData ?? data}
          series={tableSeries ?? series}
          unit={unit}
          currency={currency}
          categoryLabel={categoryLabel}
          onRowOpen={onRowOpen}
          openLabel={openLabel}
        />
      )}
      {hasContent && !showTable && (
        <div role="img" aria-label={ariaLabel ?? title} style={{ height }} className="w-full min-w-0">
          {children}
        </div>
      )}
    </Card>
  );
}
