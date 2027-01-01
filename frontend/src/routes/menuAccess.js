import { roleRoutesFor } from '@/routes/featureRoutes';
import { isBillingPath, isCrmPath } from '@/routes/moduleGating';
import { isScreenGranted } from '@/routes/permissionGating';
import { pageLabels } from '@/routes/roleMenu';
import { rolePrefix } from '@/lib/appPaths';

const PAGE_LABELS = pageLabels();

export function pageLabel(slug) {
  if (PAGE_LABELS[slug]) return PAGE_LABELS[slug];
  const words = String(slug).replace(/-/g, ' ');
  return words.charAt(0).toUpperCase() + words.slice(1);
}

export function hasRealScreen(role, slug) {
  return roleRoutesFor(role).some((route) => route.path === slug);
}

export function firstRealPage(role, pages) {
  return pages.find((slug) => hasRealScreen(role, slug)) ?? null;
}

function slugOf(role, item) {
  const prefix = `${rolePrefix(role)}/`;
  return item.to.startsWith(prefix) ? item.to.slice(prefix.length).split('?')[0] : null;
}

export function visibleMenuItems(role, items, { billingEnabled = true, crmEnabled = true, permissionCodes = null } = {}) {
  return items.filter((item) => {
    const slug = slugOf(role, item);
    if (permissionCodes != null && item.menuPermission && !permissionCodes.has(item.menuPermission)) return false;
    if (slug === null) return true;
    if (!hasRealScreen(role, slug) && !isScreenGranted(role, slug, permissionCodes)) return false;
    if (permissionCodes != null && !isScreenGranted(role, slug, permissionCodes)) return false;
    if (!billingEnabled && isBillingPath(role, slug)) return false;
    return crmEnabled || !isCrmPath(role, slug);
  });
}

export function menuNeedsModules(role, items) {
  return items.some((item) => {
    const slug = slugOf(role, item);
    return slug !== null && (isBillingPath(role, slug) || isCrmPath(role, slug));
  });
}
