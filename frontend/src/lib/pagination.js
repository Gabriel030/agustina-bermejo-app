export const STANDARD_PAGE_SIZE = 25;
export const TALL_ROW_PAGE_SIZE = 10;

export function pageRange(page, pageSize, total) {
  const from = (page - 1) * pageSize + 1;
  const to = Math.min(page * pageSize, total);
  return { from, to };
}

export function inferServerPageSize({ page, totalPages, totalCount, rowCount, pageSize }) {
  if (pageSize) return pageSize;
  if (page < totalPages) return rowCount;
  if (page > 1 && totalCount != null) return Math.round((totalCount - rowCount) / (page - 1));
  return rowCount;
}
