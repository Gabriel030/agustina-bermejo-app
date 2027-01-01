import { STAFF_ROLE_BASES, isCustomStaffRoleBase, isStaffRoleBase } from '@/lib/appPaths';
import { routes as identity } from '@/features/identity/routes';
import { routes as academicStructure } from '@/features/academic-structure/routes';
import { routes as enrollment } from '@/features/enrollment/routes';
import { routes as crm } from '@/features/crm/routes';
import { routes as attendance } from '@/features/attendance/routes';
import { routes as analytics } from '@/features/analytics/routes';
import { routes as evaluation } from '@/features/evaluation/routes';
import { routes as billing } from '@/features/billing/routes';
import { routes as graduation } from '@/features/graduation/routes';
import { routes as reports } from '@/features/reports/routes';
import { routes as announcements } from '@/features/announcements/routes';
import { routes as broadcasts } from '@/features/broadcasts/routes';
import { routes as notifications } from '@/features/notifications/routes';
import { routes as workspace } from '@/features/workspace/routes';
import { routes as platform } from '@/features/platform/routes';
import { routes as institution } from '@/features/institution/routes';
import { routes as dataImport } from '@/features/data-import/routes';
import { routes as audit } from '@/features/audit/routes';
import { routes as permissions } from '@/features/permissions/routes';
import { routes as backups } from '@/features/backups/routes';
import { routes as help } from '@/features/help/routes';
import { routes as informativeSessions } from '@/features/informative-sessions/routes';
import { routes as news } from '@/features/news/routes';
import { routes as releaseNotes } from '@/features/release-notes/routes';

export const FEATURE_ROUTES = {
  identity,
  'academic-structure': academicStructure,
  enrollment,
  crm,
  attendance,
  analytics,
  evaluation,
  billing,
  graduation,
  reports,
  announcements,
  broadcasts,
  notifications,
  workspace,
  platform,
  institution,
  'data-import': dataImport,
  audit,
  permissions,
  backups,
  help,
  'informative-sessions': informativeSessions,
  news,
  'release-notes': releaseNotes,
};

const collect = (kind) => Object.values(FEATURE_ROUTES).flatMap((featureRoutes) => featureRoutes[kind]);

export function withSubdirectorInheritance(routes) {
  return routes.map((route) =>
    route.roles.includes('administrativo') && !route.roles.includes('subdirector') && !route.excludeSubdirector
      ? { ...route, roles: [...route.roles, 'subdirector'] }
      : route,
  );
}

export const PUBLIC_ROUTES = collect('public');
export const SHARED_ROUTES = collect('shared');
export const ROLE_ROUTES = withSubdirectorInheritance(collect('role'));

const servesStaff = (route) => route.roles.some((candidate) => STAFF_ROLE_BASES.includes(candidate));

const COMMON_STAFF_ROUTES = [...new Map(ROLE_ROUTES.filter((route) => route.public && servesStaff(route)).reverse().map((route) => [route.path, route])).values()];

export const STAFF_ROUTE_PATHS = [...new Set(ROLE_ROUTES.filter(servesStaff).map((route) => route.path))];

export function roleRoutesFor(role) {
  if (isCustomStaffRoleBase(role)) return COMMON_STAFF_ROUTES;
  return ROLE_ROUTES.filter((route) => route.roles.includes(role));
}

export function foreignStaffRoutesFor(role, path) {
  if (!isStaffRoleBase(role)) return [];
  const samePath = ROLE_ROUTES.filter((route) => route.path === path);
  if (samePath.some((route) => route.roles.includes(role))) return [];
  return samePath.filter(servesStaff);
}
