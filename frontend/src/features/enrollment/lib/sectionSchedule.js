const DAY_ORDER = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

const DAY_NAMES = {
  MONDAY: 'Lunes',
  TUESDAY: 'Martes',
  WEDNESDAY: 'Miércoles',
  THURSDAY: 'Jueves',
  FRIDAY: 'Viernes',
  SATURDAY: 'Sábado',
  SUNDAY: 'Domingo',
};

function shortTime(time) {
  return String(time).slice(0, 5);
}

function minutesOf(time) {
  const [hours, minutes] = shortTime(time).split(':').map(Number);
  return hours * 60 + minutes;
}

function dayIndexOf(slot) {
  return DAY_ORDER.indexOf(slot.dayOfWeek);
}

function compareSlots(slotA, slotB) {
  return dayIndexOf(slotA) - dayIndexOf(slotB) || minutesOf(slotA.startTime) - minutesOf(slotB.startTime);
}

function describeSlot(slot) {
  return `${DAY_NAMES[slot.dayOfWeek]} ${shortTime(slot.startTime)}–${shortTime(slot.endTime)}`;
}

function collides(slotA, slotB) {
  return (
    slotA.dayOfWeek === slotB.dayOfWeek &&
    minutesOf(slotA.startTime) < minutesOf(slotB.endTime) &&
    minutesOf(slotB.startTime) < minutesOf(slotA.endTime)
  );
}

export function describeSchedule(slots) {
  if (slots.length === 0) return 'Horario a confirmar';
  return [...slots].sort(compareSlots).map(describeSlot).join(' · ');
}

export function schedulesOverlap(slotsA, slotsB) {
  return slotsA.some((slotA) => slotsB.some((slotB) => collides(slotA, slotB)));
}
