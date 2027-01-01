export const staffRoleChangeImpact = (overrides = {}) => ({
  fromRoles: ['PRECEPTOR'],
  toRoles: ['ADMINISTRATIVO'],
  gainedPermissions: [{ code: 'announcement.create', description: 'Crear avisos', fixedToDirector: false, directorIrrevocable: false, sensitive: false, kind: 'CHANGE' }],
  lostPermissions: [{ code: 'announcement.delete', description: 'Eliminar avisos', fixedToDirector: false, directorIrrevocable: false, sensitive: false, kind: 'CHANGE' }],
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
  roles: ['PRECEPTOR'],
  status: 'ACTIVE',
  telefono: null,
  username: 'mquiroga',
  createdAt: '2026-03-05T10:00:00',
  lastAccessAt: null,
  ...overrides,
});
