export const permissionCatalog = () => ({
  modules: [
    {
      module: 'announcement',
      permissions: [
        { code: 'announcement.create', description: 'Crear avisos', fixedToDirector: false, directorIrrevocable: false, sensitive: false },
        { code: 'announcement.delete', description: 'Eliminar avisos', fixedToDirector: false, directorIrrevocable: false, sensitive: false },
      ],
    },
    {
      module: 'billing',
      permissions: [{ code: 'billing.payment.revoke', description: 'Revocar la aprobación de un pago', fixedToDirector: false, directorIrrevocable: false, sensitive: true }],
    },
  ],
});

export const permissionGrid = (overrides = {}) => ({
  roles: [
    { role: 'DIRECTOR', permissionCodes: ['announcement.create', 'announcement.delete', 'billing.payment.revoke'] },
    { role: 'ADMINISTRATIVO', permissionCodes: ['announcement.create'] },
    { role: 'PRECEPTOR', permissionCodes: [] },
    { role: 'DOCENTE', permissionCodes: [] },
  ],
  editable: true,
  ...overrides,
});

export const permissionGridReadOnly = () =>
  permissionGrid({
    editable: false,
    roles: [
      { role: 'DIRECTOR', permissionCodes: ['announcement.create', 'announcement.delete', 'billing.payment.revoke'] },
      { role: 'SUBDIRECTOR', permissionCodes: ['announcement.create'] },
      { role: 'ADMINISTRATIVO', permissionCodes: ['announcement.create'] },
      { role: 'PRECEPTOR', permissionCodes: [] },
      { role: 'DOCENTE', permissionCodes: [] },
    ],
  });
