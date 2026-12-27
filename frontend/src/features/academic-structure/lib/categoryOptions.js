import { AREA_LABELS } from '@/features/enrollment';

const AREA_ENTRIES = Object.entries(AREA_LABELS).map(([value, label]) => ({ value, label }));

export const CATEGORY_OPTIONS = [{ value: '', label: 'Sin categoría' }, ...AREA_ENTRIES];

export const REQUIRED_CATEGORY_OPTIONS = [{ value: '', label: 'Elegí una categoría…' }, ...AREA_ENTRIES];

export const CATEGORY_REQUIRED_MESSAGE = 'La categoría es obligatoria.';

export function categoryLabel(area) {
  return AREA_LABELS[area] ?? 'Sin categoría';
}
