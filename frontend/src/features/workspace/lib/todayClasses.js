const WEEKDAYS = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

function dayKey(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

export function classesToday(sections, now = new Date()) {
  const weekday = WEEKDAYS[now.getDay()];
  const today = dayKey(now);
  return sections
    .filter((section) => !section.closed && (!section.termEndDate || section.termEndDate.slice(0, 10) >= today))
    .flatMap((section) =>
      (section.slots ?? [])
        .filter((slot) => slot.dayOfWeek === weekday)
        .map((slot) => ({
          sectionId: section.id,
          sectionName: section.sectionName,
          subjectName: section.subjectName,
          startTime: slot.startTime.slice(0, 5),
        })),
    )
    .sort((a, b) => a.startTime.localeCompare(b.startTime));
}
