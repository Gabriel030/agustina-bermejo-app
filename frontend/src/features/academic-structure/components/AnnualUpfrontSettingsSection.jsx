import { Card } from '@/components/Card';
import { DatePicker } from '@/components/DatePicker';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/charts/InfoTip';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';
import { cn } from '@/lib/utils';
import { formatIso } from '@/features/academic-structure/lib/billingConfigForm';
import { annualExampleOf, toPercent } from '@/features/academic-structure/lib/annualUpfrontConfiguration';

function TermsTipContent({ terms }) {
  const publishedBy = terms.publishedByName ? ` por ${terms.publishedByName}` : '';
  return (
    <>
      <b>Términos vigentes: versión {terms.versionNumber}</b>
      <span>Publicados el {formatIso(terms.publishedAt)}{publishedBy}. Aceptaron {terms.acceptedCount} alumnos.</span>
      <span>Quién lo recibe: alumnos que lo piden antes de la fecha límite y aceptan los términos. No se ofrece a quien tiene beca vigente ni deuda vencida.</span>
    </>
  );
}

function FieldHint({ error, hint }) {
  if (error) return <p role="alert" className="text-size-12 text-danger">{error}</p>;
  return <p className="text-size-12 text-ink-faint">{hint}</p>;
}

function ExampleTile({ label, value, detail, highlighted = false }) {
  return (
    <div className={cn('flex flex-col gap-1 rounded-card border p-3.5', highlighted ? 'border-primary bg-accent-soft' : 'border-border')}>
      <span className={cn('text-size-12 font-semibold', highlighted ? 'text-primary' : 'text-ink-faint')}>{label}</span>
      <span className="font-heading text-size-20 font-semibold tabular-nums text-ink">{value}</span>
      <span className="text-size-13 text-ink-soft">{detail}</span>
    </div>
  );
}

function AnnualExample({ listPrice, percent }) {
  const percentValue = toPercent(percent) || 0;
  const example = annualExampleOf({ listPrice, percent: percentValue });
  return (
    <div className="flex flex-col gap-3 border-t border-border pt-4">
      <div className="flex flex-col gap-0.5">
        <h4 className="font-heading text-size-17 font-semibold text-ink">Cómo queda un ejemplo</h4>
        <p className="text-size-13 text-ink-faint">Cuota de lista de {example.installment} por {example.installmentCount} cuotas.</p>
      </div>
      <div className="grid gap-3 sm:grid-cols-3" aria-live="polite">
        <ExampleTile label="Cuotas de lista" value={example.yearList} detail="En el año" />
        <ExampleTile label={`Pago anual con ${percentValue} %`} value={example.yearWithDiscount} detail="Un solo pago" highlighted />
        <ExampleTile label="Ahorro del alumno" value={example.saving} detail={`${example.savingPerInstallment} por cuota`} />
      </div>
    </div>
  );
}

export function AnnualUpfrontSettingsSection({ lectiveYear, baseline, form, listPrice, terms, errors, isLoading, isError, error, onRetry, onChange }) {
  if (isLoading) {
    return (
      <Card className="flex flex-col gap-3 p-5">
        <Skeleton className="h-6 w-40" />
        <Skeleton className="h-11" />
      </Card>
    );
  }
  if (isError) {
    return (
      <Card className="p-5">
        <LoadErrorState error={error} onRetry={onRetry} resource="el pago anual" bare />
      </Card>
    );
  }
  if (!baseline) {
    return (
      <Card className="p-5">
        <EmptyState
          title={`Todavía no hay un pago anual para ${lectiveYear}`}
          description="Cargalo desde Descuentos y promociones para que los alumnos puedan pagar todo el año con descuento."
        />
      </Card>
    );
  }
  const percentIsInvalid = Boolean(errors.percent);
  const deadlineIsInvalid = Boolean(errors.deadline);
  const showExample = listPrice?.listAmount && listPrice.installmentCount > 0;

  return (
    <Card className="flex flex-col gap-5 p-5">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="flex min-w-0 flex-col gap-1">
          <div className="flex items-center gap-1">
            <h3 className="font-heading text-size-17 font-semibold text-ink">Pago anual</h3>
            {terms && <InfoTip label="Términos vigentes y quién lo recibe"><TermsTipContent terms={terms} /></InfoTip>}
          </div>
          <p className="text-size-13 text-ink-faint">El alumno paga todo el año en un solo pago y recibe un descuento.</p>
        </div>
        <div className="flex min-h-11 items-center gap-3">
          <Switch id="anio-pago-anual" aria-label="Pago anual" checked={form.enabled} onCheckedChange={(checked) => onChange('enabled', checked)} />
          <span className="min-w-24 text-size-14 font-semibold text-ink">{form.enabled ? 'Activado' : 'Desactivado'}</span>
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="anio-pago-anual-fecha">Fecha límite de pedido</Label>
          <DatePicker
            id="anio-pago-anual-fecha"
            value={form.deadline}
            disabled={!form.enabled}
            aria-invalid={deadlineIsInvalid}
            onChange={(isoDate) => onChange('deadline', isoDate)}
          />
          <FieldHint error={errors.deadline} hint="Hasta ese día inclusive pueden pedirlo." />
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="anio-pago-anual-descuento">Descuento</Label>
          <div className="relative">
            <Input
              id="anio-pago-anual-descuento"
              type="number"
              min="1"
              max="100"
              step="any"
              className="pr-9 tabular-nums"
              value={form.percent}
              disabled={!form.enabled}
              aria-invalid={percentIsInvalid}
              onChange={(event) => onChange('percent', event.target.value)}
            />
            <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-size-13 text-ink-faint">%</span>
          </div>
          <FieldHint error={errors.percent} hint="Sobre el total de las cuotas del año." />
        </div>
      </div>

      {!form.enabled && (
        <Notice tone="neutral" role="status">
          Desactivado: los alumnos no ven la opción. Los pedidos ya aceptados se respetan.
        </Notice>
      )}

      {showExample && <AnnualExample listPrice={listPrice} percent={form.percent} />}
    </Card>
  );
}
