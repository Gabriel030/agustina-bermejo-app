import { formatDate } from '@/lib/billing';
import { todayIsoDate } from '@/lib/bankTransferReceipt';
import { TEACHING_MODE_LABELS } from '@/lib/teachingMode';

function startText(edition, today) {
  if (!edition.startDate) return 'Sin fecha de inicio';
  return `${edition.startDate < today ? 'Empezó' : 'Empieza'} el ${formatDate(edition.startDate)}`;
}

function seatsText(edition) {
  if (edition.full) return 'Sin cupo: lista de espera';
  if (edition.availableSeats == null) return 'Con cupo';
  return edition.availableSeats === 1 ? '1 lugar libre' : `${edition.availableSeats} lugares libres`;
}

export function courseEditionOptions(editions, today = todayIsoDate()) {
  const options = editions.map((edition) => ({
    id: edition.id,
    label: [startText(edition, today), TEACHING_MODE_LABELS[edition.teachingMode], seatsText(edition)]
      .filter(Boolean)
      .join(' · '),
  }));
  return options.map((option, index) => {
    const twins = options.filter((other) => other.label === option.label);
    if (twins.length === 1) return option;
    const { endDate } = editions[index];
    const position = twins.indexOf(option) + 1;
    return { ...option, label: `${option.label} · ${endDate ? `hasta el ${formatDate(endDate)} · ` : ''}opción ${position}` };
  });
}
