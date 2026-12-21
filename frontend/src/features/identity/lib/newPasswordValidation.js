export const PASSWORD_MIN_LENGTH = 8;
const PASSWORD_HAS_UPPERCASE_AND_DIGIT = /(?=.*[A-Z])(?=.*\d)/;

export function validateNewPassword({ currentPassword, newPassword, repeatedPassword }) {
  if (!currentPassword) return 'Ingresá la contraseña temporal que te mandamos por email.';
  if (newPassword !== repeatedPassword) return 'Las contraseñas no coinciden.';
  if (newPassword.length < PASSWORD_MIN_LENGTH) return `La contraseña debe tener al menos ${PASSWORD_MIN_LENGTH} caracteres.`;
  if (!PASSWORD_HAS_UPPERCASE_AND_DIGIT.test(newPassword)) return 'La contraseña debe tener al menos una mayúscula y un número.';
  if (newPassword === currentPassword) return 'La contraseña nueva tiene que ser distinta de la temporal.';
  return null;
}
