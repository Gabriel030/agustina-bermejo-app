import { createElement } from 'react';
import { lazyPage } from '@/routes/lazyPage';
import { pagesFor } from '@/routes/roleMenu';
import { roleRoutesFor } from '@/routes/featureRoutes';
import { isCustomStaffRoleBase } from '@/lib/appPaths';

const AlumnoLayout = lazyPage(() => import('@/layouts/AlumnoLayout'), 'AlumnoLayout');
const StaffLayout = lazyPage(() => import('@/layouts/StaffLayout'), 'StaffLayout');
const PlatformLayout = lazyPage(() => import('@/layouts/PlatformLayout'), 'PlatformLayout');

const staffLayout = (role) => Object.assign(
  function RoleStaffLayout() {
    return createElement(StaffLayout, { role });
  },
  { preload: StaffLayout.preload },
);

export const ROLE_CONFIG = {
  alumno: {
    Layout: AlumnoLayout,
    pages: pagesFor('alumno'),
  },
  docente: {
    Layout: staffLayout('docente'),
    pages: pagesFor('docente'),
  },
  preceptor: {
    Layout: staffLayout('preceptor'),
    pages: pagesFor('preceptor'),
  },
  administrativo: {
    Layout: staffLayout('administrativo'),
    pages: pagesFor('administrativo'),
  },
  subdirector: {
    Layout: staffLayout('subdirector'),
    pages: pagesFor('subdirector'),
  },
  director: {
    Layout: staffLayout('director'),
    pages: pagesFor('director'),
  },
  platform_admin: {
    Layout: PlatformLayout,
    pages: pagesFor('platform_admin'),
  },
};

const customConfigs = new Map();

function customRoleConfig(role) {
  if (!customConfigs.has(role)) {
    customConfigs.set(role, { Layout: staffLayout(role), pages: roleRoutesFor(role).map((route) => route.path) });
  }
  return customConfigs.get(role);
}

export function roleConfigFor(role) {
  return isCustomStaffRoleBase(role) ? customRoleConfig(role) : ROLE_CONFIG[role];
}
