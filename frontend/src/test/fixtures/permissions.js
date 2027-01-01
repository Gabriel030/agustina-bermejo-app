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
    { role: 'DIRECTOR', permissionCodes: ['announcement.create', 'announcement.delete', 'billing.payment.revoke'], addedPermissionCodes: [], removedPermissionCodes: [] },
    { role: 'ADMINISTRATIVO', permissionCodes: ['announcement.create'], addedPermissionCodes: [], removedPermissionCodes: [] },
    { role: 'PRECEPTOR', permissionCodes: [], addedPermissionCodes: [], removedPermissionCodes: [] },
    { role: 'DOCENTE', permissionCodes: [], addedPermissionCodes: [], removedPermissionCodes: [] },
  ],
  editable: true,
  ...overrides,
});

export const permissionGridReadOnly = () =>
  permissionGrid({
    editable: false,
    roles: [
      { role: 'DIRECTOR', permissionCodes: ['announcement.create', 'announcement.delete', 'billing.payment.revoke'], addedPermissionCodes: [], removedPermissionCodes: [] },
      { role: 'SUBDIRECTOR', permissionCodes: ['announcement.create'], addedPermissionCodes: [], removedPermissionCodes: [] },
      { role: 'ADMINISTRATIVO', permissionCodes: ['announcement.create'], addedPermissionCodes: [], removedPermissionCodes: [] },
      { role: 'PRECEPTOR', permissionCodes: [], addedPermissionCodes: [], removedPermissionCodes: [] },
      { role: 'DOCENTE', permissionCodes: [], addedPermissionCodes: [], removedPermissionCodes: [] },
    ],
  });
