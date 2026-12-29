import { filterValue, sortParam } from '@/features/crm/lib/gridState';
import { CONTACT_TYPE_LABEL, DOCUMENTATION_LABEL, LAST_CONTACT_LABEL, NEXT_TASK_LABEL, SOURCE_LABEL, STAGE_LABEL, TASK_FILTER_LABEL } from '@/features/crm/lib/prospectCrm';

export const NONE = 'none';

export const PROSPECT_GRID_COLUMNS = {
  name: 'text',
  stage: 'select',
  source: 'select',
  assignee: 'select',
  lastContactAt: 'select',
  nextTaskDueDate: 'select',
  documents: 'select',
  registeredAt: 'range',
};

export const TASK_GRID_COLUMNS = {
  description: 'text',
  prospectName: 'text',
  dueDate: 'select',
};

export const CONTACT_GRID_COLUMNS = {
  prospectName: 'text',
  type: 'select',
  note: 'text',
  author: 'select',
  createdAt: 'range',
};

export const CONTACT_GRID_DEFAULTS = {};

export const TASK_GRID_DEFAULTS = {};

function splitNone(values) {
  const list = values ?? [];
  return { ids: list.filter((value) => value !== NONE), none: list.includes(NONE) };
}

export function buildProspectParams(grid) {
  const source = splitNone(filterValue(grid.columnFilters, 'source'));
  const assignee = splitNone(filterValue(grid.columnFilters, 'assignee'));
  const registered = filterValue(grid.columnFilters, 'registeredAt');
  return {
    search: grid.search.trim() || undefined,
    name: filterValue(grid.columnFilters, 'name'),
    stages: filterValue(grid.columnFilters, 'stage'),
    sources: source.ids,
    withoutSource: source.none || undefined,
    assignedPersonIds: assignee.ids,
    unassigned: assignee.none || undefined,
    lastContact: filterValue(grid.columnFilters, 'lastContactAt'),
    nextTask: filterValue(grid.columnFilters, 'nextTaskDueDate'),
    documentation: filterValue(grid.columnFilters, 'documents'),
    registeredFrom: registered?.from || undefined,
    registeredTo: registered?.to || undefined,
  };
}

export function buildProspectListParams(grid, size) {
  return { ...buildProspectParams(grid), sort: sortParam(grid.sorting), page: grid.page - 1, size };
}

export function buildTaskParams(grid) {
  return {
    search: grid.search.trim() || undefined,
    description: filterValue(grid.columnFilters, 'description'),
    prospectName: filterValue(grid.columnFilters, 'prospectName'),
    due: filterValue(grid.columnFilters, 'dueDate'),
  };
}

export function buildTaskListParams(grid, size) {
  return { ...buildTaskParams(grid), sort: sortParam(grid.sorting), page: grid.page - 1, size };
}

export function buildContactParams(grid) {
  const author = splitNone(filterValue(grid.columnFilters, 'author'));
  const created = filterValue(grid.columnFilters, 'createdAt');
  return {
    search: grid.search.trim() || undefined,
    prospectName: filterValue(grid.columnFilters, 'prospectName'),
    note: filterValue(grid.columnFilters, 'note'),
    types: filterValue(grid.columnFilters, 'type'),
    authorPersonIds: author.ids,
    systemAuthored: author.none || undefined,
    createdFrom: created?.from || undefined,
    createdTo: created?.to || undefined,
  };
}

export function buildContactListParams(grid, size) {
  return { ...buildContactParams(grid), sort: sortParam(grid.sorting), page: grid.page - 1, size };
}

export function toProspectFacets(data) {
  if (!data) return undefined;
  return {
    stage: data.stage.map(({ value, count }) => ({ value, label: STAGE_LABEL[value] ?? value, count })),
    source: data.source.map(({ value, count }) => ({
      value: value ?? NONE,
      label: value ? (SOURCE_LABEL[value] ?? value) : 'Sin origen',
      count,
    })),
    assignee: data.assignee.map(({ personId, label, count }) => ({
      value: personId == null ? NONE : String(personId),
      label: personId == null ? 'Sin asignar' : (label ?? `Persona ${personId}`),
      count,
    })),
    lastContactAt: data.lastContact.map(({ value, count }) => ({ value, label: LAST_CONTACT_LABEL[value] ?? value, count })),
    documents: data.documentation.map(({ value, count }) => ({ value, label: DOCUMENTATION_LABEL[value] ?? value, count })),
    nextTaskDueDate: data.nextTask.map(({ value, count }) => ({ value, label: NEXT_TASK_LABEL[value] ?? value, count })),
  };
}

export function describeTaskFilters(columnFilters) {
  const dueFilter = (columnFilters ?? []).find((filter) => filter.id === 'dueDate');
  const values = Array.isArray(dueFilter?.value) ? dueFilter.value : [];
  if (!values.length) return undefined;
  const labels = values.map((value) => (TASK_FILTER_LABEL[value] ?? value).toLowerCase());
  return `Vencimiento: ${labels.join(', ')}`;
}

export function toTaskFacets(data) {
  if (!data) return undefined;
  return { dueDate: data.due.map(({ value, count }) => ({ value, label: TASK_FILTER_LABEL[value] ?? value, count })) };
}

export function toContactFacets(data) {
  if (!data) return undefined;
  return {
    type: data.type.map(({ value, count }) => ({ value, label: CONTACT_TYPE_LABEL[value] ?? value, count })),
    author: data.author.map(({ personId, label, count }) => ({
      value: personId == null ? NONE : String(personId),
      label: personId == null ? 'Sistema' : (label ?? `Persona ${personId}`),
      count,
    })),
  };
}
