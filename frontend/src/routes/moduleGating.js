import { FEATURE_ROUTES, ROLE_ROUTES, foreignStaffRoutesFor, withSubdirectorInheritance } from '@/routes/featureRoutes';

export const BILLING_MODULE = 'billing';
export const CRM_MODULE = 'crm';

function rolesServing(role, path) {
  const foreign = foreignStaffRoutesFor(role, path);
  return foreign.length === 0 ? [role] : foreign.flatMap((route) => route.roles);
}

export function isBillingPath(role, path) {
  const serving = rolesServing(role, path);
  const matches = (route) => route.path === path && route.roles.some((candidate) => serving.includes(candidate));
  return (
    withSubdirectorInheritance(FEATURE_ROUTES.billing.role).some(matches) ||
    ROLE_ROUTES.some((route) => route.module === BILLING_MODULE && matches(route))
  );
}

export function isCrmPath(role, path) {
  const serving = rolesServing(role, path);
  return withSubdirectorInheritance(FEATURE_ROUTES.crm.role).some(
    (route) => route.path === path && route.roles.some((candidate) => serving.includes(candidate)),
  );
}

export function isModuleEnabled(modules, moduleCode) {
  if (moduleCode === BILLING_MODULE) return modules.billingEnabled;
  if (moduleCode === CRM_MODULE) return modules.crmEnabled;
  return true;
}

export function moduleOfPath(role, path) {
  if (isBillingPath(role, path)) return BILLING_MODULE;
  return isCrmPath(role, path) ? CRM_MODULE : null;
}

export function moduleOfSharedPath(path) {
  return FEATURE_ROUTES.billing.shared.some((route) => route.path === path) ? BILLING_MODULE : null;
}
