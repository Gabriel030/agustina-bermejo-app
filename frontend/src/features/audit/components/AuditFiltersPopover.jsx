import { Funnel } from 'lucide-react';
import { DatePicker } from '@/components/DatePicker';
import { ColumnFilterBody } from '@/components/table/ColumnFilter';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { cn } from '@/lib/utils';
import { AUDIT_ENTITY_CODES, auditEntityLabel } from '@/features/audit/lib/auditLabels';
import { activeAuditPopoverFilters, singleAuditEntityType } from '@/features/audit/lib/auditFilters';

const ENTITY_OPTIONS = AUDIT_ENTITY_CODES.map((value) => ({ value, label: auditEntityLabel(value) }));

export function AuditFiltersPopover({ filters, onChange }) {
  const count = activeAuditPopoverFilters(filters);
  const changeEntityTypes = (selected) => {
    const entityTypes = selected ?? null;
    onChange({ ...filters, entityTypes, entityId: entityTypes?.length === 1 ? filters.entityId : '' });
  };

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
        <fieldset className="flex flex-col gap-1">
          <legend className="mb-1 text-size-13 font-semibold text-ink">Tipo de entidad</legend>
          <ColumnFilterBody
            type="select"
            label="Tipo de entidad"
            options={ENTITY_OPTIONS}
            selected={filters.entityTypes ?? undefined}
            onChange={changeEntityTypes}
          />
        </fieldset>
        <label className="flex flex-col gap-1 text-size-13 font-semibold text-ink">
          ID de entidad
          <Input
            aria-label="ID de entidad"
            placeholder="Número de la entidad"
            inputMode="numeric"
            disabled={!singleAuditEntityType(filters)}
            value={filters.entityId}
            onChange={(event) => onChange({ ...filters, entityId: event.target.value.replace(/\D/g, '') })}
          />
        </label>
      </PopoverContent>
    </Popover>
  );
}
