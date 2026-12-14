import { DOMAIN_ERROR_MESSAGES } from '@/api/domainErrorMessages';

const SAVE_FALLBACK_MESSAGE = 'No se pudo guardar. Revisá la conexión y probá de nuevo.';

export function saveErrorMessageOf(error) {
  return DOMAIN_ERROR_MESSAGES[error?.code] ?? SAVE_FALLBACK_MESSAGE;
}

export function signatoryLabel(signatory) {
  return signatory ? `${signatory.name} · ${signatory.role}` : '—';
}

export function signatoryIdOf(value) {
  return value === '' || value == null ? null : Number(value);
}

export function signatoryComparisonRows({ signers, firstId, secondId, candidates }) {
  const chosenFirst = candidates.find((candidate) => candidate.id === firstId) ?? null;
  const chosenSecond = candidates.find((candidate) => candidate.id === secondId) ?? null;
  const currentFirst = signers[0] ?? null;
  const currentSecond = signers[1] ?? null;
  const firstChanged = currentFirst?.id !== firstId;
  const secondChanged = currentSecond?.id !== secondId;
  return [
    {
      key: 'first',
      label: 'Primer firmante',
      today: signatoryLabel(currentFirst),
      next: signatoryLabel(chosenFirst),
      difference: firstChanged ? 'Cambia' : 'Sin cambios',
      unchanged: !firstChanged,
    },
    {
      key: 'second',
      label: 'Segundo firmante',
      today: signatoryLabel(currentSecond),
      next: signatoryLabel(chosenSecond),
      difference: secondChanged ? 'Cambia' : 'Sin cambios',
      unchanged: !secondChanged,
    },
  ];
}
