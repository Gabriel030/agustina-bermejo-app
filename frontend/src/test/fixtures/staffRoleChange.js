export const staffRoleChangeImpact = (overrides = {}) => ({
  fromRole: 'PRECEPTOR',
  toRole: 'ADMINISTRATIVO',
  gainedPermissions: [{ code: 'announcement.create', description: 'Crear avisos', fixedToDirector: false, directorIrrevocable: false, sensitive: false }],
  lostPermissions: [{ code: 'announcement.delete', description: 'Eliminar avisos', fixedToDirector: false, directorIrrevocable: false, sensitive: false }],
  teachingAssignmentCount: 0,
  teachingAssignments: [],
  ...overrides,
});

export const staffMember = (overrides = {}) => ({
  id: 31,
  nombre: 'Marcela',
  apellido: 'Quiroga',
  dni: '20111222',
  email: 'marcela.quiroga@demo.test',
  role: 'PRECEPTOR',
  status: 'ACTIVE',
  telefono: null,
  username: 'mquiroga',
  registeredAt: null,
  ...overrides,
});
