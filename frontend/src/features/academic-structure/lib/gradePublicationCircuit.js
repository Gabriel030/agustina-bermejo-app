export const DIRECT_CIRCUIT = 'DIRECT';
export const AUTHORIZATION_CIRCUIT = 'SECRETARIAT_AUTHORIZATION';

export const CIRCUIT_OPTIONS = [
  { value: DIRECT_CIRCUIT, label: 'El docente publica', flow: 'Borrador → Publicada' },
  { value: AUTHORIZATION_CIRCUIT, label: 'Dirección autoriza antes', flow: 'Borrador → Pendiente de autorización → Publicada' },
];

export function circuitLabel(value) {
  return CIRCUIT_OPTIONS.find((option) => option.value === value)?.label ?? '—';
}
