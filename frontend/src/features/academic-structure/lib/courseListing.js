import { editionPhase } from '@/features/academic-structure/lib/courseEditions';
import { parsearFecha } from '@/lib/comisiones';

const OCCUPIABLE_PHASES = ['UPCOMING', 'REGISTRATION_OPEN', 'IN_PROGRESS'];

export const COURSE_WARNINGS = {
  MISSING_PRICE: 'Sin precio',
  MISSING_PRECEPTOR: 'Sin preceptor',
  FULL_WITH_WAITLIST: 'Completa con lista de espera',
};

export function liveCourseCycles(cycles, now = new Date()) {
  return cycles
    .filter((cycle) => cycle.courseId != null)
    .map((cycle) => ({ ...cycle, phase: editionPhase(cycle, now) }))
    .filter((cycle) => cycle.phase !== 'FINISHED' && cycle.phase !== 'REJECTED');
}

export function isOccupiable(cycle) {
  return OCCUPIABLE_PHASES.includes(cycle.phase);
}

export function cycleSeats(occupancy) {
  const limited = (occupancy?.sections ?? []).filter((section) => section.capacity > 0);
  return limited.reduce(
    (total, section) => ({ enrolled: total.enrolled + section.enrolled, capacity: total.capacity + section.capacity }),
    { enrolled: 0, capacity: 0 },
  );
}

export function waitlistedInFullSections(occupancy) {
  return (occupancy?.sections ?? [])
    .filter((section) => section.available === 0 && section.waitlisted > 0)
    .reduce((total, section) => total + section.waitlisted, 0);
}

export function cycleWarnings(cycle, occupancy) {
  const warnings = [];
  if (isOccupiable(cycle) && !cycle.preceptorNames?.length) warnings.push('MISSING_PRECEPTOR');
  if (waitlistedInFullSections(occupancy) > 0) warnings.push('FULL_WITH_WAITLIST');
  return warnings;
}

function nextStartDate(cycles, now) {
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  return cycles
    .filter((cycle) => isOccupiable(cycle) && cycle.startDate && parsearFecha(cycle.startDate) >= today)
    .map((cycle) => cycle.startDate)
    .sort()[0] ?? null;
}

function occupancyPercent(cycles, occupancies) {
  const seats = cycles.map((cycle) => cycleSeats(occupancies.get(cycle.id)));
  const capacity = seats.reduce((total, seat) => total + seat.capacity, 0);
  if (!capacity) return null;
  return Math.round((seats.reduce((total, seat) => total + seat.enrolled, 0) / capacity) * 100);
}

export function buildCourseRows({ courses, cycles, occupancies, checkPrices, now = new Date() }) {
  const live = liveCourseCycles(cycles, now);
  return courses.map((course) => {
    const own = live.filter((cycle) => cycle.courseId === course.id);
    const warnings = own.flatMap((cycle) =>
      cycleWarnings(cycle, occupancies.get(cycle.id)).map((kind) => ({ kind, cycle })),
    );
    if (checkPrices && course.status === 'ACTIVE' && course.price == null) warnings.unshift({ kind: 'MISSING_PRICE', cycle: null });
    return {
      id: course.id,
      name: course.name,
      status: course.status,
      cycleCount: own.length,
      nextStart: nextStartDate(own, now),
      occupancy: occupancyPercent(own.filter(isOccupiable), occupancies),
      warnings,
    };
  });
}
