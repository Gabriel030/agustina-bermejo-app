export const ACCOUNT_STATUS = {
  ACTIVE: { tone: 'success', label: 'Cuenta activa' },
  INVITATION_PENDING: { tone: 'warning', label: 'Invitación pendiente', detail: 'Se le envió una contraseña temporal que todavía está vigente' },
  NEVER_SIGNED_IN: { tone: 'neutral', label: 'Nunca ingresó', detail: 'No activó la cuenta y no tiene una contraseña temporal vigente' },
};

export function awaitsInvitation(person) {
  return !!person?.accountStatus && person.accountStatus !== 'ACTIVE';
}
