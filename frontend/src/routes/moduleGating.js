import { FEATURE_ROUTES, ROLE_ROUTES, withSubdirectorInheritance } from '@/routes/featureRoutes';

export const BILLING_MODULE = 'billing';

export function isBillingPath(role, path) {
  const matches = (route) => route.path === path && route.roles.includes(role);
  return (
    withSubdirectorInheritance(FEATURE_ROUTES.billing.role).some(matches) ||
    ROLE_ROUTES.some((route) => route.module === BILLING_MODULE && matches(route))
  );
}

export function isModuleEnabled(modules, moduleCode) {
  return moduleCode === BILLING_MODULE ? modules.billingEnabled : true;
}

export function moduleOfPath(role, path) {
  return isBillingPath(role, path) ? BILLING_MODULE : null;
}

export function moduleOfSharedPath(path) {
  return FEATURE_ROUTES.billing.shared.some((route) => route.path === path) ? BILLING_MODULE : null;
}
