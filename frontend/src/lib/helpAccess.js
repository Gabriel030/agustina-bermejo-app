const ROLE_WITHOUT_HELP = 'alumno';

export function canReadHelp(roleBase) {
  return Boolean(roleBase) && roleBase !== ROLE_WITHOUT_HELP;
}
