import { SlidersHorizontal } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Sheet, SheetClose, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle, SheetTrigger } from '@/components/ui/sheet';
import { ColumnFilterBody } from './ColumnFilter';
import { columnFilterOptions, filterConfig } from './columnFilterConfig';
import { isFilterActive } from './filterState';

function sortableColumns(table) {
  return table
    .getAllLeafColumns()
    .filter((column) => column.getCanSort() && typeof column.columnDef.header === 'string' && column.columnDef.header !== '');
}

function filterableColumns(table, facets) {
  return table.getAllLeafColumns().filter((column) => {
    const config = filterConfig(column);
    if (!config.filterable) return false;
    return config.type !== 'select' || columnFilterOptions(column, facets).length > 1 || isFilterActive(column.getFilterValue());
  });
}

function SortSelect({ table, columns }) {
  const current = table.getState().sorting[0];
  const value = current ? `${current.id}:${current.desc ? 'desc' : 'asc'}` : undefined;
  return (
    <Select
      value={value}
      onValueChange={(next) => {
        const [id, direction] = next.split(':');
        table.setSorting([{ id, desc: direction === 'desc' }]);
      }}
    >
      <SelectTrigger aria-label="Ordenar por" className="w-full max-md:data-[size=default]:h-11">
        <SelectValue placeholder="Ordenar por" />
      </SelectTrigger>
      <SelectContent>
        {columns.flatMap((column) => [
          <SelectItem key={`${column.id}:asc`} value={`${column.id}:asc`}>
            {column.columnDef.header} (menor a mayor)
          </SelectItem>,
          <SelectItem key={`${column.id}:desc`} value={`${column.id}:desc`}>
            {column.columnDef.header} (mayor a menor)
          </SelectItem>,
        ])}
      </SelectContent>
    </Select>
  );
}

export function MobileFilterPanel({ table, facets, activeCount, onClearAll, totalCount }) {
  'use no memo';
  const sortable = sortableColumns(table);
  const filterable = filterableColumns(table, facets);
  if (!sortable.length && !filterable.length) return null;

  return (
    <Sheet>
      <SheetTrigger asChild>
        <Button type="button" variant="outline" className="min-h-11 gap-2 self-start px-3 font-semibold" data-filtering={activeCount > 0}>
          <SlidersHorizontal className="size-4" />
          {activeCount > 0 ? `Ordenar y filtrar (${activeCount})` : 'Ordenar y filtrar'}
        </Button>
      </SheetTrigger>
      <SheetContent side="bottom" className="max-h-[85dvh] overflow-y-auto">
        <SheetHeader>
          <SheetTitle>Ordenar y filtrar</SheetTitle>
          <SheetDescription>Los filtros se aplican al instante.</SheetDescription>
        </SheetHeader>
        <div className="flex flex-col gap-4 px-4">
          {sortable.length > 0 && (
            <div className="flex flex-col gap-1">
              <span className="text-xs font-semibold uppercase tracking-wide text-ink-faint">Ordenar por</span>
              <SortSelect table={table} columns={sortable} />
            </div>
          )}
          {filterable.map((column) => {
            const config = filterConfig(column);
            return (
              <fieldset key={column.id} className="flex flex-col gap-1 border-t border-border pt-3">
                <legend className="text-xs font-semibold uppercase tracking-wide text-ink-faint">{config.title}</legend>
                <ColumnFilterBody
                  type={config.type}
                  rangeKind={config.rangeKind}
                  single={Boolean(column.columnDef.meta?.filterSingle)}
                  label={config.title}
                  options={columnFilterOptions(column, facets)}
                  selected={column.getFilterValue()}
                  onChange={(next) => column.setFilterValue(next)}
                  touch
                />
              </fieldset>
            );
          })}
        </div>
        <SheetFooter>
          {activeCount > 0 && (
            <Button type="button" variant="outline" className="min-h-11" onClick={onClearAll}>
              Limpiar todos
            </Button>
          )}
          <SheetClose asChild>
            <Button type="button" className="min-h-11">
              {totalCount != null ? `Ver ${totalCount} ${totalCount === 1 ? 'resultado' : 'resultados'}` : 'Listo'}
            </Button>
          </SheetClose>
        </SheetFooter>
      </SheetContent>
    </Sheet>
  );
}
