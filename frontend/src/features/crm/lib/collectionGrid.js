import { filterValue, sortParam } from '@/features/crm/lib/gridState';
import { NONE } from '@/features/crm/lib/prospectGrid';
import { DEFAULT_COLLECTION_SORTING, LAST_CONTACT_LABEL, NEXT_TASK_LABEL, PROMISE_STATE_LABEL } from '@/features/crm/lib/collectionCase';

export const COLLECTION_PAGE_SIZE = 10;

export const COLLECTION_GRID_COLUMNS = {
  days: 'range',
  promise: 'select',
  assignee: 'select',
  lastContact: 'select',
  nextTask: 'select',
};

function splitNone(values) {
  const list = values ?? [];
  return { ids: list.filter((value) => value !== NONE), none: list.includes(NONE) };
}

export function effectiveCollectionSorting(sorting) {
  return sorting.length ? sorting : DEFAULT_COLLECTION_SORTING;
}

export function buildCollectionParams(grid) {
  const assignee = splitNone(filterValue(grid.columnFilters, 'assignee'));
  const days = filterValue(grid.columnFilters, 'days');
  return {
    q: grid.search.trim() || undefined,
    promises: filterValue(grid.columnFilters, 'promise'),
    assigneeIds: assignee.ids,
    unassigned: assignee.none || undefined,
    lastContact: filterValue(grid.columnFilters, 'lastContact'),
    nextTask: filterValue(grid.columnFilters, 'nextTask'),
    daysFrom: days?.from || undefined,
    daysTo: days?.to || undefined,
  };
}

export function buildCollectionListParams(grid, size) {
  return {
    ...buildCollectionParams(grid),
    sort: sortParam(effectiveCollectionSorting(grid.sorting)),
    page: grid.page - 1,
    size,
  };
}

export function toCollectionFacets(data) {
  if (!data) return undefined;
  return {
    promise: data.promises.map(({ value, count }) => ({ value, label: PROMISE_STATE_LABEL[value] ?? value, count })),
    assignee: data.assignees.map(({ personId, name, count }) => ({
      value: personId == null ? NONE : String(personId),
      label: personId == null ? 'Sin asignar' : (name ?? `Persona ${personId}`),
      count,
    })),
    lastContact: data.lastContact.map(({ value, count }) => ({ value, label: LAST_CONTACT_LABEL[value] ?? value, count })),
    nextTask: data.nextTask.map(({ value, count }) => ({ value, label: NEXT_TASK_LABEL[value] ?? value, count })),
  };
}
