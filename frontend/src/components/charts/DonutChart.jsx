import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts';
import { ChartFrame } from './ChartFrame';
import { formatChartValue, numericValue } from './chartFormat';
import { GRID_COLOR, useChartAnimation } from './chartTheme';

function toPieces(slices) {
  return slices.map((slice) => ({ ...slice, value: numericValue(slice.value) ?? 0 }));
}

function sumOf(pieces) {
  return pieces.reduce((total, piece) => total + piece.value, 0);
}

function DonutLegend({ pieces, unit, currency }) {
  return (
    <ul className="flex w-full flex-col gap-2 sm:w-auto sm:min-w-44">
      {pieces.map((piece) => (
        <li key={piece.key} className="flex items-center justify-between gap-3 text-sm">
          <span className="flex min-w-0 items-center gap-2 text-ink-soft">
            <span className="size-2.5 shrink-0 rounded-full" style={{ background: piece.color }} />
            <span className="truncate">{piece.label}</span>
          </span>
          <span className="font-semibold tabular-nums text-ink">{formatChartValue(piece.value, { unit, currency })}</span>
        </li>
      ))}
    </ul>
  );
}

function DonutBody({ pieces, total, centerLabel, unit, currency }) {
  const animation = useChartAnimation();
  return (
    <div className="flex h-full min-h-0 flex-col items-center justify-center gap-4 sm:flex-row sm:gap-6">
      <div className="relative h-full max-h-60 min-h-40 w-full max-w-60 shrink-0">
        <ResponsiveContainer width="100%" height="100%">
          <PieChart>
            <Pie
              data={pieces}
              dataKey="value"
              nameKey="label"
              innerRadius="64%"
              outerRadius="92%"
              stroke={GRID_COLOR}
              strokeWidth={1}
              isAnimationActive={animation.isAnimationActive}
              animationDuration={animation.animationDuration}
            >
              {pieces.map((piece) => (
                <Cell key={piece.key} fill={piece.color} />
              ))}
            </Pie>
            <Tooltip formatter={(value) => formatChartValue(value, { unit, currency })} />
          </PieChart>
        </ResponsiveContainer>
        <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center">
          <span className="text-xs text-ink-soft">{centerLabel}</span>
          <span className="font-heading text-size-16 font-bold tabular-nums text-ink">{formatChartValue(total, { unit, currency })}</span>
        </div>
      </div>
      <DonutLegend pieces={pieces} unit={unit} currency={currency} />
    </div>
  );
}

export function DonutChart({
  title,
  subtitle,
  info,
  badge,
  ariaLabel,
  slices,
  centerLabel,
  centerValue,
  unit,
  currency,
  tableData,
  tableSeries,
  categoryLabel,
  loading,
  error,
  onRetry,
  unavailableText,
  emptyTitle,
  emptyDescription,
  height = 240,
  className,
  onRowOpen,
  openLabel,
  summary,
}) {
  const pieces = toPieces(slices ?? []);
  const total = centerValue ?? sumOf(pieces);

  return (
    <ChartFrame
      title={title}
      subtitle={subtitle}
      info={info}
      badge={badge}
      ariaLabel={ariaLabel}
      data={pieces}
      tableData={tableData}
      tableSeries={tableSeries}
      summary={summary}
      unit={unit}
      currency={currency}
      categoryLabel={categoryLabel}
      loading={loading}
      error={error}
      onRetry={onRetry}
      unavailableText={unavailableText}
      height={height}
      emptyTitle={emptyTitle}
      emptyDescription={emptyDescription}
      className={className}
      onRowOpen={onRowOpen}
      openLabel={openLabel}
    >
      <DonutBody pieces={pieces} total={total} centerLabel={centerLabel} unit={unit} currency={currency} />
    </ChartFrame>
  );
}
