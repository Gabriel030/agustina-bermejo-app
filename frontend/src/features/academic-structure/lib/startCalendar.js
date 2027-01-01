const MONTHS_SHOWN = 3;

export function monthKey(year, monthIndex) {
  const date = new Date(year, monthIndex, 1);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
}

export function monthLabel(key) {
  const [year, month] = key.split('-').map(Number);
  const name = new Date(year, month - 1, 1).toLocaleDateString('es-AR', { month: 'long' });
  return `${name.charAt(0).toUpperCase()}${name.slice(1)} ${year}`;
}

export function buildStartMonths({ cycles, offset, now = new Date() }) {
  return Array.from({ length: MONTHS_SHOWN }, (_, index) => {
    const key = monthKey(now.getFullYear(), now.getMonth() + offset + index);
    const starts = cycles
      .filter((cycle) => cycle.startDate?.startsWith(key))
      .sort((a, b) => a.startDate.localeCompare(b.startDate) || a.courseName.localeCompare(b.courseName, 'es'));
    return { key, label: monthLabel(key), starts };
  });
}
