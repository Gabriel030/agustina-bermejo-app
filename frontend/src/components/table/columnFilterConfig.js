export function filterConfig(column) {
  const meta = column.columnDef.meta ?? {};
  return {
    filterable: Boolean(meta.filterable),
    type: meta.filterType ?? 'select',
    rangeKind: meta.rangeKind ?? 'amount',
    single: Boolean(meta.filterSingle),
    title: meta.filterTitle ?? String(column.columnDef.header),
  };
}

export function columnFilterOptions(column, facets) {
  const meta = column.columnDef.meta ?? {};
  const source = facets
    ? (facets[column.id] ?? [])
    : meta.filterOptions
      ? meta.filterOptions
      : Array.from(column.getFacetedUniqueValues().entries()).map(([value, count]) => ({ value, count }));
  return source
    .map((option) => ({
      ...option,
      label: option.label ?? (meta.filterLabel ? meta.filterLabel(option.value) : String(option.value)),
    }))
    .sort((a, b) => (meta.keepOrder ? 0 : a.label.localeCompare(b.label, 'es')));
}
