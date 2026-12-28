import { useId, useMemo, useState } from 'react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ComposedChart,
  LabelList,
  Legend,
  Line,
  LineChart,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import { ChartFrame } from './ChartFrame';
import { detectCurrency, formatAxisValue, formatChartValue, normalizeChartData } from './chartFormat';
import { AXIS_COLOR, GOAL_COLOR, GRID_COLOR, seriesColor, useChartAnimation } from './chartTheme';

const AXIS_TICK = { fill: AXIS_COLOR, fontSize: 12 };
const AXIS_WIDTH = 64;
const LEFT_AXIS = 'left';
const RIGHT_AXIS = 'right';
const HATCH = 'hatch';
const HORIZONTAL_LABEL_WIDTH = 150;
const HORIZONTAL_LABEL_MAX_CHARS = 22;

function truncateLabel(value) {
  const text = String(value ?? '');
  return text.length > HORIZONTAL_LABEL_MAX_CHARS ? `${text.slice(0, HORIZONTAL_LABEL_MAX_CHARS - 1)}…` : text;
}

export function GoalLine({ value, label, axis = LEFT_AXIS }) {
  if (value == null) return null;
  return (
    <ReferenceLine
      yAxisId={axis}
      y={value}
      stroke={GOAL_COLOR}
      strokeDasharray="6 4"
      ifOverflow="extendDomain"
      label={{ value: label, position: 'insideTopRight', dy: -8, fill: GOAL_COLOR, fontSize: 12 }}
    />
  );
}

function ChartTooltip({ active, payload, label, unit, currency, unitBySeries }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-card border border-border bg-surface px-3 py-2 text-xs shadow-popover">
      <div className="mb-1 font-semibold text-ink">{label}</div>
      <div className="flex flex-col gap-0.5">
        {payload.map((entry) => (
          <div key={entry.dataKey} className="flex items-center justify-between gap-4 text-ink-soft">
            <span className="flex items-center gap-1.5">
              <span className="size-2 rounded-full" style={{ background: entry.color }} />
              {entry.name}
            </span>
            <span className="font-medium tabular-nums text-ink">
              {formatChartValue(entry.value, { unit: unitBySeries[entry.dataKey] ?? unit, currency })}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
}

const CHART_BY_VARIANT = {
  bar: BarChart,
  stackedBar: BarChart,
  line: LineChart,
  area: AreaChart,
  composed: ComposedChart,
};

function HatchPatterns({ series, patternIdOf }) {
  const hatched = series.map((item, index) => ({ item, color: seriesColor(item, index) })).filter(({ item }) => item.pattern === HATCH);
  if (hatched.length === 0) return null;
  return (
    <defs>
      {hatched.map(({ item, color }) => (
        <pattern key={item.key} id={patternIdOf(item)} width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
          <rect width="6" height="6" fill={color} fillOpacity={0.25} />
          <line x1="0" y1="0" x2="0" y2="6" stroke={color} strokeWidth="3" />
        </pattern>
      ))}
    </defs>
  );
}

function ToggleLegend({ series, hiddenKeys, onToggle, patternIdOf }) {
  return (
    <div className="flex flex-wrap justify-center gap-1 pt-2">
      {series.map((item, index) => {
        const color = seriesColor(item, index);
        const visible = !hiddenKeys.has(item.key);
        const lastVisible = visible && hiddenKeys.size === series.length - 1;
        return (
          <Button
            key={item.key}
            type="button"
            variant="ghost"
            size="sm"
            aria-pressed={visible}
            disabled={lastVisible}
            onClick={() => onToggle(item.key)}
            className={cn('inline-flex min-h-11 items-center gap-1.5 rounded-full px-3 text-xs font-medium hover:bg-row-hover', visible ? 'text-ink-soft' : 'text-ink-faint line-through')}
          >
            <svg aria-hidden="true" className="size-3 shrink-0" viewBox="0 0 12 12">
              <rect x="0.5" y="0.5" width="11" height="11" rx="3" fill={item.pattern === HATCH ? `url(#${patternIdOf(item)})` : color} stroke={color} />
            </svg>
            {item.label}
          </Button>
        );
      })}
    </div>
  );
}

function renderSeries(variant, item, index, animation, valueLabels, labelFormat, horizontal, rows, rowColor, valueLabelFormatter, patternIdOf, hiddenKeys) {
  const color = seriesColor(item, index);
  const yAxisId = item.axis === RIGHT_AXIS ? RIGHT_AXIS : LEFT_AXIS;
  const common = { dataKey: item.key, name: item.label, yAxisId, hide: hiddenKeys.has(item.key), ...animation };
  const kind = variant === 'composed' ? item.type ?? 'bar' : variant;
  if (kind === 'line') {
    return (
      <Line
        key={item.key}
        {...common}
        type="monotone"
        stroke={color}
        strokeWidth={2.5}
        dot={{ r: 3, fill: color, strokeWidth: 0 }}
        activeDot={{ r: 5 }}
        connectNulls={false}
      />
    );
  }
  if (kind === 'area') {
    return <Area key={item.key} {...common} type="monotone" stackId="stack" stroke={color} fill={color} fillOpacity={0.35} />;
  }
  const stackId = item.stack ?? (variant === 'stackedBar' ? 'stack' : undefined);
  const formatLabel = (value) =>
    valueLabelFormatter ? valueLabelFormatter(value) : formatChartValue(value, { unit: item.unit ?? labelFormat.unit, currency: labelFormat.currency });
  const radius = horizontal ? [0, 6, 6, 0] : stackId ? 0 : [6, 6, 0, 0];
  return (
    <Bar key={item.key} {...common} fill={item.pattern === HATCH ? `url(#${patternIdOf(item)})` : color} stroke={item.pattern === HATCH ? color : undefined} stackId={stackId} radius={stackId ? 0 : radius} maxBarSize={horizontal ? 18 : 48} background={horizontal ? { fill: 'var(--neutral-bg)', radius: 6 } : undefined}>
      {horizontal && rowColor && rows.map((row, rowIndex) => <Cell key={rowIndex} fill={rowColor(row) ?? color} />)}
      {valueLabels && <LabelList
          dataKey={item.key}
          position={horizontal ? 'right' : 'top'}
          fill={AXIS_COLOR}
          fontSize={12}
          fontWeight={600}
          formatter={formatLabel}
        />}
    </Bar>
  );
}

export function CartesianChart({
  variant,
  title,
  subtitle,
  info,
  badge,
  ariaLabel,
  data,
  series: requestedSeries,
  tableSeries,
  summary,
  unit,
  currency,
  goal,
  loading,
  error,
  onRetry,
  unavailableText,
  height,
  categoryLabel,
  emptyTitle,
  emptyDescription,
  className,
  onCategoryClick,
  openLabel,
  valueLabels = false,
  toggleWhenEmpty,
  orientation = 'vertical',
  rowColor,
  valueLabelFormatter,
  domainMax,
  yDomain,
  toggleableLegend = false,
  defaultTable = false,
}) {
  const horizontal = orientation === 'horizontal' && variant === 'bar';
  const animation = useChartAnimation();
  const Chart = CHART_BY_VARIANT[variant];
  const series = useMemo(
    () => (requestedSeries.some((item) => item.axis !== RIGHT_AXIS) ? requestedSeries : requestedSeries.map((item) => ({ ...item, axis: undefined }))),
    [requestedSeries],
  );
  const goalAxis = series.some((item) => item.axis === RIGHT_AXIS) ? goal?.axis : LEFT_AXIS;
  const showLegend = series.length > 1;
  const unitBySeries = Object.fromEntries(series.filter((item) => item.unit).map((item) => [item.key, item.unit]));
  const rows = useMemo(() => normalizeChartData(data, series), [data, series]);
  const resolvedCurrency = currency ?? detectCurrency(data, series) ?? 'ARS';
  const rightSeries = series.filter((item) => item.axis === RIGHT_AXIS);
  const leftUnit = unit ?? series.find((item) => item.axis !== RIGHT_AXIS)?.unit;
  const rightUnit = rightSeries[0]?.unit;
  const openRow = onCategoryClick ? (row) => onCategoryClick(row) : undefined;
  const chartId = useId().replace(/:/g, '');
  const patternIdOf = (item) => `hatch-${chartId}-${item.key}`;
  const [hiddenKeys, setHiddenKeys] = useState(() => new Set());
  const toggleSeries = (key) =>
    setHiddenKeys((current) => {
      const next = new Set(current);
      if (next.has(key)) next.delete(key);
      else next.add(key);
      return next;
    });

  return (
    <ChartFrame
      title={title}
      subtitle={subtitle}
      info={info}
      badge={badge}
      ariaLabel={ariaLabel}
      data={data}
      series={series}
      tableSeries={tableSeries}
      summary={summary}
      unit={leftUnit}
      currency={resolvedCurrency}
      categoryLabel={categoryLabel}
      loading={loading}
      error={error}
      onRetry={onRetry}
      unavailableText={unavailableText}
      height={height}
      emptyTitle={emptyTitle}
      emptyDescription={emptyDescription}
      className={className}
      toggleWhenEmpty={toggleWhenEmpty}
      defaultTable={defaultTable}
      onRowOpen={openRow}
      openLabel={openLabel}
    >
      <ResponsiveContainer width="100%" height="100%">
        <Chart
          data={rows}
          layout={horizontal ? 'vertical' : undefined}
          margin={{ top: valueLabels && !horizontal ? 20 : 8, right: horizontal ? 64 : 8, bottom: 0, left: 0 }}
          accessibilityLayer={false}
          onClick={
            openRow
              ? (state) => {
                  const row = rows.find((candidate) => candidate.label === state?.activeLabel);
                  if (row) openRow(row);
                }
              : undefined
          }
        >
          <HatchPatterns series={series} patternIdOf={patternIdOf} />
          {horizontal ? (
            <>
              <XAxis type="number" hide domain={[0, domainMax ?? 'dataMax']} />
              <YAxis
                yAxisId={LEFT_AXIS}
                type="category"
                dataKey="label"
                tick={AXIS_TICK}
                tickLine={false}
                axisLine={false}
                width={HORIZONTAL_LABEL_WIDTH}
                interval={0}
                tickFormatter={truncateLabel}
              />
            </>
          ) : (
            <>
              {!valueLabels && <CartesianGrid stroke={GRID_COLOR} strokeDasharray="3 3" vertical={false} />}
              <XAxis dataKey="label" tick={AXIS_TICK} tickLine={false} axisLine={{ stroke: GRID_COLOR }} />
              <YAxis
                yAxisId={LEFT_AXIS}
                hide={valueLabels}
                domain={yDomain}
                tick={AXIS_TICK}
                tickLine={false}
                axisLine={false}
                width={AXIS_WIDTH}
                tickFormatter={(value) => formatAxisValue(value, { unit: leftUnit, currency: resolvedCurrency })}
              />
            </>
          )}
          {!horizontal && rightSeries.length > 0 && (
            <YAxis
              yAxisId={RIGHT_AXIS}
              orientation="right"
              tick={AXIS_TICK}
              tickLine={false}
              axisLine={false}
              width={AXIS_WIDTH}
              tickFormatter={(value) => formatAxisValue(value, { unit: rightUnit, currency: resolvedCurrency })}
            />
          )}
          <Tooltip
            cursor={{ fill: 'var(--accent-soft)', opacity: 0.5 }}
            content={<ChartTooltip unit={leftUnit} currency={resolvedCurrency} unitBySeries={unitBySeries} />}
          />
          {showLegend && toggleableLegend && (
            <Legend content={<ToggleLegend series={series} hiddenKeys={hiddenKeys} onToggle={toggleSeries} patternIdOf={patternIdOf} />} />
          )}
          {showLegend && !toggleableLegend && <Legend iconType="circle" wrapperStyle={{ fontSize: 12, color: AXIS_COLOR }} />}
          {series.map((item, index) => renderSeries(variant, item, index, animation, valueLabels, { unit: leftUnit, currency: resolvedCurrency }, horizontal, rows, rowColor, valueLabelFormatter, patternIdOf, hiddenKeys))}
          {goal && !horizontal && <GoalLine value={goal.value} label={goal.label} axis={goalAxis} />}
        </Chart>
      </ResponsiveContainer>
    </ChartFrame>
  );
}
