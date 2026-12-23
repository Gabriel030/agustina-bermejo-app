import { Funnel } from 'lucide-react';
import { DatePicker } from '@/components/DatePicker';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { NativeSelect } from '@/components/ui/native-select';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { cn } from '@/lib/utils';
import { AUDIT_ENTITY_CODES, auditEntityLabel } from '@/features/audit/lib/auditLabels';
import { activeAuditPopoverFilters } from '@/features/audit/lib/auditFilters';

export function AuditFiltersPopover({ filters, onChange }) {
  const count = activeAuditPopoverFilters(filters);

  return (
    <Popover>
      <PopoverTrigger asChild>
        <Button
          type="button"
          variant="outline"
          aria-label={count ? `Filtros, ${count} ${count === 1 ? 'activo' : 'activos'}` : 'Filtros'}
          data-filtering={count > 0}
          className={cn('gap-1.5 font-semibold text-ink-soft max-md:h-11', count > 0 && 'border-primary bg-accent-soft text-primary')}
        >
          <Funnel aria-hidden="true" className={cn('size-4', count > 0 && 'fill-current')} />
          Filtros
          {count > 0 && <span className="tabular-nums">({count})</span>}
        </Button>
      </PopoverTrigger>
      <PopoverContent align="end" className="flex w-72 flex-col gap-3 bg-dialog-bg p-3" aria-label="Filtros de auditoría">
        <fieldset className="flex flex-col gap-2">
          <legend className="mb-1 text-size-13 font-semibold text-ink">Fecha</legend>
          <label className="flex flex-col gap-1 text-size-12 font-semibold text-ink-soft">
            Desde
            <DatePicker aria-label="Fecha desde" value={filters.from} onChange={(from) => onChange({ ...filters, from })} />
          </label>
          <label className="flex flex-col gap-1 text-size-12 font-semibold text-ink-soft">
            Hasta
            <DatePicker aria-label="Fecha hasta" value={filters.to} onChange={(to) => onChange({ ...filters, to })} />
          </label>
        </fieldset>
        <label className="flex flex-col gap-1 text-size-13 font-semibold text-ink">
          Tipo de entidad
          <NativeSelect
            aria-label="Tipo de entidad"
            value={filters.entityType}
            onChange={(event) => onChange({ ...filters, entityType: event.target.value, entityId: '' })}
          >
            <option value="">Todas</option>
            {AUDIT_ENTITY_CODES.map((code) => (
              <option key={code} value={code}>{auditEntityLabel(code)}</option>
            ))}
          </NativeSelect>
        </label>
        <label className="flex flex-col gap-1 text-size-13 font-semibold text-ink">
          ID de entidad
          <Input
            aria-label="ID de entidad"
            placeholder="Número de la entidad"
            inputMode="numeric"
            disabled={!filters.entityType}
            value={filters.entityId}
            onChange={(event) => onChange({ ...filters, entityId: event.target.value.replace(/\D/g, '') })}
          />
        </label>
      </PopoverContent>
    </Popover>
  );
}
