export const UNDO_REASON_MAX_LENGTH = 500;

export const ALLOCATION_ALREADY_UNDONE_CODE = 'PAYMENT_ALLOCATION_REJECTED';
export const ALLOCATION_NOT_FOUND_CODE = 'PAYMENT_ALLOCATION_NOT_FOUND';

export const UNDO_MESSAGES = {
  reasonRequired: 'Indicá el motivo para deshacer la imputación.',
  alreadyUndone: 'Esta imputación ya estaba deshecha. Actualizá la lista para ver el estado actual.',
  notFound: 'La imputación ya no existe. Actualizamos la lista.',
  failed: 'No pudimos deshacer la imputación. Probá de nuevo en unos segundos.',
  done: 'Imputación deshecha.',
  doneHint: 'Si querés aplicar ese saldo a otra factura, usá «Imputar saldo a favor».',
};

export function validateUndoReason(reason) {
  return reason.trim() ? null : UNDO_MESSAGES.reasonRequired;
}

export function isUndoable(allocation) {
  return !allocation.undone;
}
