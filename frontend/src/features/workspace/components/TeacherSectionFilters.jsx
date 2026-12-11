import { SlidersHorizontal } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { PENDING_FILTER_OPTIONS, SORT_OPTIONS } from '../lib/teacherSections';

export function FilterSelects({ filters, careers, onChange, showSort }) {
  return (
    <>
      <NativeSelect
        aria-label="Carrera"
        className="w-full md:w-auto md:min-w-48"
        value={filters.career}
        onChange={(event) => onChange({ career: event.target.value })}
      >
        <NativeSelectOption value="">Todas las carreras</NativeSelectOption>
        {careers.map((career) => (
          <NativeSelectOption key={career} value={career}>
            {career}
          </NativeSelectOption>
        ))}
      </NativeSelect>
      <NativeSelect
        aria-label="Pendiente"
        className="w-full md:w-auto md:min-w-48"
        value={filters.pending}
        onChange={(event) => onChange({ pending: event.target.value })}
      >
        <NativeSelectOption value="">Todos los pendientes</NativeSelectOption>
        {PENDING_FILTER_OPTIONS.map((option) => (
          <NativeSelectOption key={option.value} value={option.value}>
            {option.label}
          </NativeSelectOption>
        ))}
      </NativeSelect>
      {showSort && (
        <NativeSelect
          aria-label="Ordenar por"
          className="w-full"
          value={filters.sort}
          onChange={(event) => onChange({ sort: event.target.value })}
        >
          {SORT_OPTIONS.map((option) => (
            <NativeSelectOption key={option.value} value={option.value}>
              {option.label}
            </NativeSelectOption>
          ))}
        </NativeSelect>
      )}
    </>
  );
}

export function MobileFilterSheet({ open, onOpenChange, activeCount, filters, careers, onChange, onClear }) {
  return (
    <>
      <Button type="button" variant="outline" className="min-h-11 shrink-0" onClick={() => onOpenChange(true)}>
        <SlidersHorizontal aria-hidden="true" className="size-4" />
        Filtrar{activeCount > 0 ? ` (${activeCount})` : ''}
      </Button>
      <Sheet open={open} onOpenChange={onOpenChange}>
        <SheetContent side="bottom" className="max-h-[85dvh] rounded-t-card p-4">
          <SheetHeader className="p-0">
            <SheetTitle>Filtrar comisiones</SheetTitle>
            <SheetDescription>Elegí carrera, pendiente y orden.</SheetDescription>
          </SheetHeader>
          <div className="flex flex-col gap-3">
            <FilterSelects filters={filters} careers={careers} onChange={onChange} showSort />
          </div>
          <div className="flex flex-col gap-2">
            <Button type="button" className="min-h-11" onClick={() => onOpenChange(false)}>
              Ver resultados
            </Button>
            {activeCount > 0 && (
              <Button type="button" variant="outline" className="min-h-11" onClick={onClear}>
                Limpiar filtros
              </Button>
            )}
          </div>
        </SheetContent>
      </Sheet>
    </>
  );
}
