import { Navigate, matchPath } from 'react-router-dom';
import { rolePrefix } from '@/lib/appPaths';

function isRedirect(route) {
  return route.element?.type === Navigate;
}

function nameFor(route, labels, relativePath) {
  if (route.screenName) return route.screenName;
  if (Array.isArray(route.trail)) return route.trail.map(([label]) => label).join(' › ');
  return labels[relativePath] ?? null;
}

function paramCountOf(pattern) {
  return pattern.split('/').filter((segment) => segment.startsWith(':')).length;
}

function toEntry(route, roleBase, labels) {
  const relativePath = route.path.replace(/^\/+/, '');
  const pattern = `${rolePrefix(roleBase)}/${relativePath}`;
  return {
    pattern,
    name: nameFor(route, labels, relativePath),
    roleBase,
    paramCount: paramCountOf(pattern),
  };
}

export function buildScreenRegistry({ publicRoutes, sharedRoutes, roleRoutes, labels }) {
  const publicEntries = publicRoutes.filter((route) => !isRedirect(route)).map((route) => toEntry(route, null, labels));
  const sharedEntries = sharedRoutes.filter((route) => !isRedirect(route)).map((route) => toEntry(route, null, labels));
  const roleEntries = roleRoutes
    .filter((route) => !isRedirect(route))
    .flatMap((route) => route.roles.map((roleBase) => toEntry(route, roleBase, labels)));
  return [...publicEntries, ...sharedEntries, ...roleEntries];
}

export function detectScreen(pathname, registry) {
  const matching = registry.filter((entry) => matchPath({ path: entry.pattern, end: true }, pathname));
  return [...matching].sort((a, b) => a.paramCount - b.paramCount)[0] ?? null;
}
