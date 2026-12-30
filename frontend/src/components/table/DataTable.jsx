import { Fragment, useCallback, useEffect, useRef, useState } from 'react';
import {
  flexRender,
  getCoreRowModel,
  getExpandedRowModel,
  getFacetedRowModel,
  getFacetedUniqueValues,
  getFilteredRowModel,
  getPaginationRowModel,
  getSortedRowModel,
  useReactTable,
} from '@tanstack/react-table';
import { ChevronDown, ChevronRight, ChevronUp, ChevronsUpDown } from 'lucide-react';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/Skeleton';
import { Paginador } from '@/components/Paginador';
import { EmptyState } from '@/components/EmptyState';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { DEFAULT_PAGE_SIZE, inferServerPageSize } from '@/lib/pagination';
import { cn } from '@/lib/utils';
import { ColumnFilter } from './ColumnFilter';
import { MobileFilterPanel } from './MobileFilterPanel';
import { columnFilterOptions, filterConfig } from './columnFilterConfig';
import { countActiveFilters, filterFnFor, isFilterActive } from './filterState';
import { multiSelectFilter } from './multiSelectFilter';

const EXPANDER_COLUMN_ID = 'expander';
const CHEVRON_COLUMN_ID = 'rowChevron';
const FRAME_CLASS =
  'flex flex-col rounded-card border border-border bg-surface px-4 in-data-[slot=card]:rounded-none in-data-[slot=card]:border-0 in-data-[slot=card]:bg-transparent';
const FOOTER_CLASS = '-mx-4 px-4';
const LOADING_ROWS = 4;
const END_FADE_MASK = 'linear-gradient(to right, black calc(100% - 36px), transparent)';
const END_FADE_STYLE = { maskImage: END_FADE_MASK, WebkitMaskImage: END_FADE_MASK };
const STICKY_SHADOW = 'shadow-(--sh-sticky-left)';
const STICKY_HEAD_CLASS = `sticky left-0 z-20 bg-(--table-head-bg) ${STICKY_SHADOW}`;
const STICKY_CELL_CLASS = `sticky left-0 z-10 bg-dialog-bg ${STICKY_SHADOW}`;

function resolveExpandLabel(expandLabel, row) {
  return typeof expandLabel === 'function' ? expandLabel(row.original) : expandLabel;
}

function ExpandToggle({ row, label }) {
  'use no memo';
  return (
    <Button
      type="button"
      variant="ghost"
      size="icon"
      className="max-md:size-11"
      aria-label={label}
      aria-expanded={row.getIsExpanded()}
      onClick={row.getToggleExpandedHandler()}
    >
      <ChevronDown className={cn('size-4 transition-transform', row.getIsExpanded() && 'rotate-180')} />
    </Button>
  );
}

function RowChevron() {
  return <ChevronRight aria-hidden="true" className="size-4 text-ink-faint" />;
}

function SortIcon({ direction }) {
  if (direction === 'asc') return <ChevronUp className="size-3.5 text-primary" />;
  if (direction === 'desc') return <ChevronDown className="size-3.5 text-primary" />;
  return <ChevronsUpDown className="size-3.5 opacity-30" />;
}

const STICKY_START_CELL = 'sticky left-0 z-20 bg-dialog-bg shadow-(--sh-sticky-left)';

function stickyStartClass(meta, compact) {
  return compact && meta.stickyStart ? STICKY_START_CELL : undefined;
}

function useHorizontalOverflow(dependency) {
  const scrollRef = useRef(null);
  const [hasMoreToRight, setHasMoreToRight] = useState(false);
  const measure = useCallback(() => {
    const node = scrollRef.current;
    if (!node) return;
    setHasMoreToRight(node.scrollWidth - node.clientWidth - node.scrollLeft > 6);
  }, []);
  useEffect(() => {
    measure();
    window.addEventListener('resize', measure);
    return () => window.removeEventListener('resize', measure);
  }, [measure, dependency]);
  return { scrollRef, hasMoreToRight, measure };
}

function HeaderCell({ header, compact, facets }) {
  'use no memo';
  const column = header.column;
  const meta = column.columnDef.meta ?? {};
  const label =
    column.id === CHEVRON_COLUMN_ID ? (
      <span className="sr-only">Abrir</span>
    ) : column.columnDef.header === '' ? (
      <span className="sr-only">Acciones</span>
    ) : (
      flexRender(column.columnDef.header, header.getContext())
    );
  const sortDirection = column.getIsSorted();
  const ariaSort = sortDirection === 'asc' ? 'ascending' : sortDirection === 'desc' ? 'descending' : undefined;

  const filterColumn = meta.filterColumnId ? header.getContext().table.getColumn(meta.filterColumnId) : column;
  const config = filterConfig(filterColumn);
  const filterOptions = config.filterable && config.type === 'select' ? columnFilterOptions(filterColumn, facets) : [];
  const showFilter =
    config.filterable &&
    (config.type !== 'select' || filterOptions.length > 1 || meta.filterAlways || isFilterActive(filterColumn.getFilterValue()));

  return (
    <TableHead
      scope="col"
      aria-sort={ariaSort}
      className={cn(
        meta.align === 'right' && 'text-right',
        meta.sticky && STICKY_HEAD_CLASS,
        meta.headerClassName,
        compact && meta.stickyStart && 'sticky left-0 z-30 bg-(--table-head-bg) shadow-(--sh-sticky-left)',
      )}
    >
      <div className={cn('flex items-center gap-1', meta.align === 'right' && 'justify-end')}>
        {column.getCanSort() ? (
          <button
            type="button"
            onClick={column.getToggleSortingHandler()}
            className="flex items-center gap-1 uppercase hover:text-foreground pointer-coarse:min-h-11"
          >
            {label}
            <SortIcon direction={sortDirection} />
          </button>
        ) : (
          label
        )}
        {showFilter && (
          <ColumnFilter
            type={config.type}
            rangeKind={config.rangeKind}
            single={config.single}
            label={config.title}
            options={filterOptions}
            selected={filterColumn.getFilterValue()}
            onChange={(value) => filterColumn.setFilterValue(value)}
          />
        )}
      </div>
    </TableHead>
  );
}

const INTERACTIVE_SELECTOR = 'a, button, input, select, textarea, label, [role="checkbox"], [role="switch"], [role^="menuitem"]';
const ROW_FOCUS_CLASS = 'cursor-pointer focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-(--focus-ring)';

function isInteractiveTarget(event) {
  return !event.currentTarget.contains(event.target) || Boolean(event.target.closest(INTERACTIVE_SELECTOR));
}

function rowClickHandler(row, onRowClick, expandOnRowClick) {
  if (!onRowClick && !expandOnRowClick) return undefined;
  return (event) => {
    if (isInteractiveTarget(event)) return;
    if (expandOnRowClick) row.toggleExpanded();
    if (onRowClick) onRowClick(row.original);
  };
}

function rowKeyboardProps(row, onRowClick) {
  if (!onRowClick) return {};
  return {
    tabIndex: 0,
    onKeyDown: (event) => {
      if (event.target !== event.currentTarget || (event.key !== 'Enter' && event.key !== ' ')) return;
      event.preventDefault();
      onRowClick(row.original);
    },
  };
}

function RowCard({ row, renderExpanded, expandLabel, onRowClick, expandOnRowClick }) {
  'use no memo';
  const cells = row.getVisibleCells().filter((cell) => cell.column.id !== EXPANDER_COLUMN_ID && cell.column.id !== CHEVRON_COLUMN_ID);
  const titleCells = cells.filter((cell) => cell.column.columnDef.meta?.cardTitle);
  const isActionCell = (cell) => cell.column.columnDef.header === '' || cell.column.columnDef.meta?.cardAction === true;
  const fieldCells = cells.filter((cell) => !cell.column.columnDef.meta?.cardTitle && !isActionCell(cell));
  const actionCells = cells.filter(isActionCell);
  return (
    <div
      className={cn('flex flex-col gap-2 border-b border-border py-3 last:border-b-0', (onRowClick || expandOnRowClick) && ROW_FOCUS_CLASS)}
      onClick={rowClickHandler(row, onRowClick, expandOnRowClick && renderExpanded)}
      {...rowKeyboardProps(row, onRowClick)}
    >
      {titleCells.map((cell, index) => (
        <div key={cell.id} className="flex min-w-0 items-center justify-between gap-2 text-sm text-ink">
          <div className="min-w-0 flex-1">{flexRender(cell.column.columnDef.cell, cell.getContext())}</div>
          {index === 0 && onRowClick && <RowChevron />}
        </div>
      ))}
      {fieldCells.map((cell) => {
        const meta = cell.column.columnDef.meta ?? {};
        const header = typeof cell.column.columnDef.header === 'string' ? cell.column.columnDef.header : meta.cardLabel;
        if (meta.hideInCard) return null;
        if (meta.cardBlock) {
          return (
            <div key={cell.id} className="flex flex-col gap-0.5">
              {typeof header === 'string' && header !== '' && (
                <span className="text-xs font-semibold uppercase tracking-wide text-ink-faint">{header}</span>
              )}
              <div className="min-w-0 text-sm text-ink">{flexRender(cell.column.columnDef.cell, cell.getContext())}</div>
            </div>
          );
        }
        return (
          <div key={cell.id} className="flex items-center justify-between gap-3">
            {typeof header === 'string' && header !== '' && (
              <span className="text-xs font-semibold uppercase tracking-wide text-ink-faint">{header}</span>
            )}
            <div className="ml-auto min-w-0 text-right text-sm text-ink">
              {flexRender(cell.column.columnDef.cell, cell.getContext())}
            </div>
          </div>
        );
      })}
      {onRowClick && titleCells.length === 0 && (
        <div className="flex justify-end">
          <RowChevron />
        </div>
      )}
      {(actionCells.length > 0 || renderExpanded) && (
        <div className="flex items-center justify-between gap-2 border-t border-border pt-2 text-sm">
          <div className="flex min-w-0 flex-1 flex-col gap-2">
            {actionCells.map((cell) => (
              <div key={cell.id}>{flexRender(cell.column.columnDef.cell, cell.getContext())}</div>
            ))}
          </div>
          {renderExpanded && <ExpandToggle row={row} label={resolveExpandLabel(expandLabel, row)} />}
        </div>
      )}
      {renderExpanded && row.getIsExpanded() && (
        <div className="cursor-auto border-t border-border pt-2" onClick={(event) => event.stopPropagation()}>
          {renderExpanded(row)}
        </div>
      )}
    </div>
  );
}

function resolveUpdater(updater, current) {
  return typeof updater === 'function' ? updater(current) : updater;
}

function withFilterType(columns) {
  if (!columns.some((column) => column.meta?.filterType)) return columns;
  return columns.map((column) => {
    const fn = column.filterFn ? undefined : filterFnFor(column.meta?.filterType);
    return fn ? { ...column, filterFn: fn } : column;
  });
}

function StateBlock({ kind, errorMessage, onRetry, emptyState, filteredEmptyState, activeCount, onClearFilters }) {
  if (kind === 'loading') {
    return (
      <div className="flex flex-col gap-2 p-2" aria-label="Cargando">
        {Array.from({ length: LOADING_ROWS }, (_, index) => (
          <Skeleton key={index} className="h-12 w-full rounded-card" />
        ))}
      </div>
    );
  }
  const clearAll =
    activeCount > 0 ? (
      <Button type="button" variant="outline" className="pointer-coarse:min-h-11" onClick={onClearFilters}>
        Limpiar todos los filtros
      </Button>
    ) : null;
  if (kind === 'error') {
    return (
      <EmptyState
        title={errorMessage}
        action={
          (onRetry || clearAll) && (
            <div className="flex flex-wrap items-center justify-center gap-2">
              {onRetry && (
                <Button type="button" variant="outline" className="pointer-coarse:min-h-11" onClick={onRetry}>
                  Reintentar
                </Button>
              )}
              {clearAll}
            </div>
          )
        }
      />
    );
  }
  if (activeCount > 0 && filteredEmptyState) return filteredEmptyState;
  if (activeCount > 0) {
    return (
      <EmptyState
        title="Ningún resultado con estos filtros"
        description="Probá quitar algún filtro para ver más filas."
        action={clearAll}
      />
    );
  }
  return emptyState ?? <EmptyState title="Sin resultados" />;
}

function ServerFooter({ stateKind, isFetching, pagination, onPageChange, rowCount }) {
  if (stateKind || !pagination) return null;
  const totalPages = Math.max(1, pagination.totalPages ?? 1);
  if (pagination.totalCount == null) {
    return <Paginador page={pagination.page} totalPages={totalPages} onChange={onPageChange ?? (() => {})} className={FOOTER_CLASS} />;
  }
  return (
    <Paginador
      page={pagination.page}
      totalPages={totalPages}
      onChange={onPageChange ?? (() => {})}
      total={pagination.totalCount}
      pageSize={inferServerPageSize({ ...pagination, totalPages, rowCount })}
      busy={isFetching}
      alwaysShowRange
      className={FOOTER_CLASS}
    />
  );
}

export function DataTable({
  columns,
  data,
  getRowId,
  isLoading = false,
  isError = false,
  onRetry,
  errorMessage = 'No pudimos cargar los datos.',
  emptyState,
  filteredEmptyState,
  renderExpanded,
  expandLabel = 'Ver detalle',
  expandOnRowClick = false,
  onRowClick,
  isRowClickable,
  initialSorting = [],
  minWidth = 640,
  mobileLayout = 'cards',
  compact = false,
  initialColumnVisibility = {},
  initialExpanded = {},
  columnFilters,
  onColumnFiltersChange,
  manual = false,
  sorting,
  onSortingChange,
  facets,
  pagination,
  onPageChange,
  isFetching = false,
  pageSize = DEFAULT_PAGE_SIZE,
  className,
  caption,
}) {
  'use no memo';
  const isCompactViewport = useMediaQuery('(max-width: 767px)');
  const isCardMode = isCompactViewport && mobileLayout === 'cards';

  const baseColumns = withFilterType(columns);
  const chevronColumns =
    onRowClick && !renderExpanded
      ? [
          ...baseColumns,
          {
            id: CHEVRON_COLUMN_ID,
            header: '',
            enableSorting: false,
            enableColumnFilter: false,
            meta: { headerClassName: 'w-10' },
            cell: ({ row }) => (rowAction(row) ? <RowChevron /> : null),
          },
        ]
      : baseColumns;
  const rowAction = (row) => (onRowClick && (!isRowClickable || isRowClickable(row.original)) ? onRowClick : undefined);
  const allColumns = renderExpanded
    ? [
        ...baseColumns,
        {
          id: EXPANDER_COLUMN_ID,
          header: '',
          enableSorting: false,
          enableColumnFilter: false,
          meta: { headerClassName: 'w-12' },
          cell: ({ row }) => <ExpandToggle row={row} label={resolveExpandLabel(expandLabel, row)} />,
        },
      ]
    : chevronColumns;

  const externallyPaged = Boolean(pagination) && !manual;
  const clientPageSize = manual || externallyPaged ? 0 : pageSize;
  const overflow = useHorizontalOverflow(data);

  const controlledFilters = columnFilters ?? (manual ? [] : undefined);
  const controlledSorting = sorting ?? (manual ? [] : undefined);

  function handleFiltersChange(updater) {
    if (!manual) return onColumnFiltersChange?.(updater);
    onColumnFiltersChange?.(resolveUpdater(updater, controlledFilters));
    return onPageChange?.(1);
  }

  function handleSortingChange(updater) {
    onSortingChange?.(resolveUpdater(updater, controlledSorting));
    return manual ? onPageChange?.(1) : undefined;
  }

  const controlledState = {
    ...(controlledFilters !== undefined ? { columnFilters: controlledFilters } : {}),
    ...(controlledSorting !== undefined ? { sorting: controlledSorting } : {}),
  };

  const table = useReactTable({
    data: data ?? [],
    columns: allColumns,
    getRowId,
    initialState: {
      sorting: initialSorting,
      columnVisibility: initialColumnVisibility,
      expanded: initialExpanded,
      ...(clientPageSize ? { pagination: { pageIndex: 0, pageSize: clientPageSize } } : {}),
    },
    ...(Object.keys(controlledState).length ? { state: controlledState } : {}),
    ...(controlledFilters !== undefined ? { onColumnFiltersChange: handleFiltersChange } : {}),
    ...(controlledSorting !== undefined ? { onSortingChange: handleSortingChange } : {}),
    ...(manual
      ? { manualFiltering: true, manualSorting: true, manualPagination: true, enableMultiSort: false, sortDescFirst: false }
      : {}),
    defaultColumn: { filterFn: multiSelectFilter, enableColumnFilter: false },
    getRowCanExpand: () => Boolean(renderExpanded),
    autoResetExpanded: false,
    getCoreRowModel: getCoreRowModel(),
    getFilteredRowModel: getFilteredRowModel(),
    getSortedRowModel: getSortedRowModel(),
    ...(clientPageSize ? { getPaginationRowModel: getPaginationRowModel() } : {}),
    getExpandedRowModel: getExpandedRowModel(),
    getFacetedRowModel: getFacetedRowModel(),
    getFacetedUniqueValues: getFacetedUniqueValues(),
  });

  const activeCount = countActiveFilters(table.getState().columnFilters);
  const stateKind = isLoading ? 'loading' : isError ? 'error' : !data?.length ? 'empty' : null;
  const stateNode = stateKind ? (
    <StateBlock
      kind={stateKind}
      errorMessage={errorMessage}
      onRetry={onRetry}
      emptyState={emptyState}
      filteredEmptyState={filteredEmptyState}
      activeCount={activeCount}
      onClearFilters={() => table.resetColumnFilters(true)}
    />
  ) : null;

  if (!manual && stateKind === 'loading') {
    return (
      <div className={cn(FRAME_CLASS, 'gap-2 py-4', className)} aria-busy="true" aria-label="Cargando">
        {Array.from({ length: LOADING_ROWS }, (_, index) => (
          <Skeleton key={index} className="h-12 w-full rounded-card" />
        ))}
      </div>
    );
  }

  if (!manual && stateKind === 'error') {
    return (
      <div className={cn(FRAME_CLASS, className)}>
        <EmptyState
          title={errorMessage}
          action={
            onRetry && (
              <Button type="button" variant="outline" onClick={onRetry}>
                Reintentar
              </Button>
            )
          }
        />
      </div>
    );
  }

  if (!manual && stateKind === 'empty') {
    return <div className={cn(FRAME_CLASS, className)}>{emptyState ?? <EmptyState title="Sin resultados" />}</div>;
  }

  const rows = stateKind ? [] : table.getRowModel().rows;
  const filteredCount = table.getFilteredRowModel().rows.length;
  const clientPaged = Boolean(clientPageSize);
  const pager = manual || externallyPaged ? null : (
    <Paginador
      page={clientPaged ? table.getState().pagination.pageIndex + 1 : 1}
      totalPages={clientPaged ? table.getPageCount() : 1}
      onChange={(next) => table.setPageIndex(next - 1)}
      total={filteredCount}
      pageSize={clientPaged ? clientPageSize : Math.max(filteredCount, 1)}
      alwaysShowRange
      className={FOOTER_CLASS}
    />
  );

  if (!manual && !rows.length) {
    return (
      <div className={cn(FRAME_CLASS, className)}>
        {filteredEmptyState ?? (
          <EmptyState
            variant="filtered"
            title="Ningún resultado con estos filtros"
            description="Probá quitar algún filtro para ver más filas."
            action={
              <Button type="button" variant="outline" onClick={() => table.resetColumnFilters()}>
                Limpiar filtros
              </Button>
            }
          />
        )}
      </div>
    );
  }

  const footer = manual || externallyPaged ? (
    <ServerFooter stateKind={stateKind} isFetching={isFetching} pagination={pagination} onPageChange={onPageChange} rowCount={data?.length ?? 0} />
  ) : null;

  if (isCardMode) {
    return (
      <div className="flex flex-col gap-2">
        {!(stateKind === 'empty' && activeCount === 0) && (
          <MobileFilterPanel
            table={table}
            facets={manual ? facets : undefined}
            activeCount={activeCount}
            onClearAll={() => table.resetColumnFilters(true)}
            totalCount={manual ? pagination?.totalCount : filteredCount}
          />
        )}
        <div role={caption ? 'group' : undefined} aria-label={caption || undefined} className={cn(FRAME_CLASS, 'gap-2 py-3', className)}>
          {stateNode && <div aria-busy={stateKind === 'loading' ? 'true' : undefined}>{stateNode}</div>}
          <div className={cn('flex flex-col', isFetching && 'opacity-60')} aria-busy={isFetching ? 'true' : undefined}>
            {rows.map((row) => (
              <RowCard
                key={row.id}
                row={row}
                renderExpanded={renderExpanded}
                expandLabel={expandLabel}
                onRowClick={rowAction(row)}
                expandOnRowClick={expandOnRowClick}
              />
            ))}
          </div>
          {pager}
          {footer}
        </div>
      </div>
    );
  }

  const tableNode = (
    <Table
      className={cn(compact && 'w-max min-w-full border-separate border-spacing-0', className)}
      containerClassName={compact ? 'overflow-visible' : undefined}
      style={{ minWidth: `max(100%, ${minWidth}px)` }}
    >
      {caption && <caption className="sr-only">{caption}</caption>}
      <TableHeader>
        {table.getHeaderGroups().map((headerGroup) => (
          <TableRow key={headerGroup.id}>
            {headerGroup.headers.map((header) => (
              <HeaderCell key={header.id} header={header} compact={compact} facets={manual ? (facets ?? {}) : undefined} />
            ))}
          </TableRow>
        ))}
      </TableHeader>
      <TableBody aria-busy={stateKind === 'loading' || isFetching ? 'true' : undefined} className={cn(isFetching && 'opacity-60')}>
        {stateNode && (
          <TableRow className="hover:bg-transparent">
            <TableCell colSpan={allColumns.length} className="p-0 whitespace-normal">
              {stateNode}
            </TableCell>
          </TableRow>
        )}
        {rows.map((row) => (
          <Fragment key={row.id}>
            <TableRow
              className={cn((rowAction(row) || expandOnRowClick) && ROW_FOCUS_CLASS, compact && 'group h-[46px]')}
              onClick={rowClickHandler(row, rowAction(row), expandOnRowClick && renderExpanded)}
              {...rowKeyboardProps(row, rowAction(row))}
            >
              {row.getVisibleCells().map((cell) => {
                const meta = cell.column.columnDef.meta ?? {};
                const CellComponent = meta.rowHeader ? TableHead : TableCell;
                return (
                  <CellComponent
                    key={cell.id}
                    {...(meta.rowHeader ? { scope: 'row' } : {})}
                    className={cn(
                      meta.rowHeader && 'h-auto p-2 text-sm font-normal normal-case tracking-normal text-foreground',
                      meta.align === 'right' && 'text-right',
                      meta.sticky && STICKY_CELL_CLASS,
                      compact && 'border-t border-border py-1',
                      stickyStartClass(meta, compact),
                      compact && meta.stickyStart && 'group-hover:bg-accent-soft',
                    )}
                  >
                    {flexRender(cell.column.columnDef.cell, cell.getContext())}
                  </CellComponent>
                );
              })}
            </TableRow>
            {renderExpanded && row.getIsExpanded() && (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={allColumns.length} className="bg-neutral-bg/40 p-0 whitespace-normal">
                  {renderExpanded(row)}
                </TableCell>
              </TableRow>
            )}
          </Fragment>
        ))}
      </TableBody>
    </Table>
  );

  if (!compact) {
    return (
      <div className={FRAME_CLASS}>
        {tableNode}
        {pager}
        {footer}
      </div>
    );
  }

  return (
    <div className={FRAME_CLASS}>
      <div className="relative">
        <div
          ref={overflow.scrollRef}
          onScroll={overflow.measure}
          style={overflow.hasMoreToRight ? END_FADE_STYLE : undefined}
          className="max-h-[calc(100dvh-13rem)] w-full overflow-auto overscroll-x-contain rounded-card"
        >
          {tableNode}
        </div>
        <div
          aria-hidden="true"
          data-testid="overflow-indicator"
          className={cn(
            'pointer-events-none absolute right-2 bottom-2 flex items-center gap-0.5 rounded-full border border-border bg-surface px-2.5 py-1 text-xs text-ink-soft transition-opacity motion-reduce:transition-none',
            overflow.hasMoreToRight ? 'opacity-100' : 'opacity-0',
          )}
        >
          Más columnas
          <ChevronRight className="size-3.5" />
        </div>
      </div>
      {pager}
      {footer}
    </div>
  );
}
