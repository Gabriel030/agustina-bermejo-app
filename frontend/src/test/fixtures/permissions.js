export const permissionCatalog = () => ({
  modules: [
    {
      module: 'announcement',
      permissions: [
        { code: 'announcement.create', description: 'Crear avisos', fixedToDirector: false, directorIrrevocable: false, sensitive: false, kind: 'CHANGE' },
        { code: 'announcement.delete', description: 'Eliminar avisos', fixedToDirector: false, directorIrrevocable: false, sensitive: false, kind: 'CHANGE' },
      ],
    },
    {
      module: 'billing',
      permissions: [{ code: 'billing.payment.revoke', description: 'Revocar la aprobación de un pago', fixedToDirector: false, directorIrrevocable: false, sensitive: true, kind: 'MONEY' }],
    },
  ],
});

export const permissionGrid = (overrides = {}) => ({
  roles: [
    { role: 'DIRECTOR', permissionCodes: ['announcement.create', 'announcement.delete', 'billing.payment.revoke'], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [] },
    { role: 'ADMINISTRATIVO', permissionCodes: ['announcement.create'], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [] },
    { role: 'PRECEPTOR', permissionCodes: [], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [] },
    { role: 'DOCENTE', permissionCodes: [], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [] },
  ],
  editable: true,
  ...overrides,
});

export const permissionGridReadOnly = () =>
  permissionGrid({
    editable: false,
    roles: [
      { role: 'DIRECTOR', permissionCodes: ['announcement.create', 'announcement.delete', 'billing.payment.revoke'], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [] },
      { role: 'SUBDIRECTOR', permissionCodes: ['announcement.create'], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [] },
      { role: 'ADMINISTRATIVO', permissionCodes: ['announcement.create'], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [] },
      { role: 'PRECEPTOR', permissionCodes: [], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [] },
      { role: 'DOCENTE', permissionCodes: [], addedPermissionCodes: [], removedPermissionCodes: [], extendedPersonCount: 0, extensionCounts: [] },
    ],
  });

const role = (code, label, displayOrder, overrides = {}) => ({
  code,
  label,
  displayOrder,
  system: true,
  staff: code !== 'ALUMNO',
  teaches: code === 'DOCENTE',
  admitsPreceptorAssignment: code === 'PRECEPTOR',
  assignableAsOwner: false,
  moneyAccess: 'NONE',
  personCount: 0,
  description: '',
  version: 0,
  addedCount: 0,
  removedCount: 0,
  ...overrides,
});

export const customRole = (overrides = {}) => role('TESORERIA', 'Tesorería', 8, { system: false, ...overrides });

export const roleCatalog = (extra = []) => ({
  roles: [
    role('DIRECTOR', 'Director', 1),
    role('SUBDIRECTOR', 'Subdirector', 2),
    role('ADMINISTRATIVO', 'Administrativo', 3),
    role('PRECEPTOR', 'Preceptor', 4),
    role('DOCENTE', 'Docente', 5),
    role('ALUMNO', 'Alumno', 6),
    ...extra,
  ],
});
