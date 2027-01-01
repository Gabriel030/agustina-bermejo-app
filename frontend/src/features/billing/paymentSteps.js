export const TRANSFER_STEPS = [
  { key: 'medio', label: 'Medio' },
  { key: 'datos', label: 'Transferir' },
  { key: 'comprobante', label: 'Comprobante' },
  { key: 'estado', label: 'Seguimiento' },
];

export const CARD_STEPS = [
  { key: 'medio', label: 'Medio' },
  { key: 'pago', label: 'Pago' },
  { key: 'confirmacion', label: 'Confirmación' },
];

export function visitedUpTo(steps, current) {
  return steps.slice(0, steps.findIndex((step) => step.key === current) + 1).map((step) => step.key);
}

export function methodSelectionPath(invoiceId) {
  return `/alumno/pagos/${invoiceId}/seleccion?elegir=1`;
}
