import { isPathWithin } from '@/routes/navModel';

function pathOf(to) {
  return to.split('?')[0].replace(/\/$/, '');
}

function findMenuEntry(groups, pathname) {
  const entries = groups.flatMap((group) => group.items.map((item) => ({ group, item })));
  const matches = entries.filter(({ item }) => isPathWithin(pathOf(item.to), pathname));
  return matches.sort((a, b) => pathOf(b.item.to).length - pathOf(a.item.to).length)[0] ?? null;
}

function detailLevels(screenPath, pathname, detailTrail) {
  if (pathname === screenPath) return [];
  const screenIndex = detailTrail.findIndex((crumb) => crumb.to && pathOf(crumb.to) === screenPath);
  if (screenIndex >= 0) return detailTrail.slice(screenIndex + 1);
  return detailTrail.slice(-1);
}

export function composeMenuTrail(groups, pathname, detailTrail) {
  if (!groups) return detailTrail;
  const current = pathname.replace(/\/$/, '');
  const entry = findMenuEntry(groups, current);
  if (!entry || !entry.group.label) return detailTrail;
  const screenPath = pathOf(entry.item.to);
  if (current !== screenPath && detailTrail.length === 0) return detailTrail;
  const details = detailLevels(screenPath, current, detailTrail);
  const screen = { label: entry.item.label, ...(details.length > 0 && { to: entry.item.to }) };
  return [{ label: entry.group.label, to: entry.group.items[0].to }, screen, ...details];
}
