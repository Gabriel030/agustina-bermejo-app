import { Link, NavLink, useLocation } from 'react-router-dom';
import { cn } from '@/lib/utils';
import { Button } from '@/components/ui/button';
import { InstitutionBrand } from '@/components/InstitutionBrand';
import { RoleSwitcher } from '@/components/RoleSwitcher';
import { ApprovalsShortcut } from '@/components/ApprovalsShortcut';
import { StatusPill } from '@/components/StatusPill';
import { ThemeToggle } from '@/components/ThemeToggle';
import { UserAvatar } from '@/components/UserAvatar';
import { MENU_ROW, MenuLink, TOP_NAV_BUTTON, TOP_NAV_BUTTON_ACTIVE, TOP_NAV_BUTTON_COMPACT, TopNavMenu } from '@/components/TopNavMenu';
import { TopNavGridPanel } from '@/components/TopNavGridPanel';
import { TopNavCatalogPanel } from '@/features/enrollment';
import { NotificationBell } from '@/features/notifications';
import { usePrimerosPasos } from '@/features/onboarding';
import { PeopleSearch } from '@/features/people-search';
import { ReleaseNotesDot, useReleaseNotesBadge } from '@/features/release-notes';
import { CircleHelp } from 'lucide-react';
import { canReadHelp } from '@/lib/helpAccess';
import { useAuth } from '@/context/AuthContext';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useTopNavMenus } from '@/hooks/useTopNavMenus';
import { TOP_NAV_BREAKPOINTS } from '@/components/topNavBreakpoint';
import { NavItemCount } from '@/components/NavItemCount';
import { navItemAriaLabel } from '@/lib/navItemAriaLabel';
import { buildTopNavEntries, isPathWithin } from '@/routes/navModel';

function BarLink({ item, compact }) {
  return (
    <NavLink to={item.to} aria-label={navItemAriaLabel(item)} className={({ isActive }) => cn(TOP_NAV_BUTTON, compact && TOP_NAV_BUTTON_COMPACT, isActive && TOP_NAV_BUTTON_ACTIVE)}>
      {item.label}
      <NavItemCount item={item} />
    </NavLink>
  );
}

function GroupMenu({ entry, pathname, menus, compact }) {
  return (
    <TopNavMenu
      id={entry.id}
      menus={menus}
      open={menus.openId === entry.id}
      active={entry.items.some((item) => isPathWithin(item.to, pathname))}
      wide={entry.wide}
      triggerClassName={compact ? TOP_NAV_BUTTON_COMPACT : undefined}
      trigger={entry.label}
    >
      {entry.sections ? (
        menus.openId === entry.id && <TopNavGridPanel title={entry.label} sections={entry.sections} menus={menus} />
      ) : (
        <ul aria-label={entry.label}>
          {entry.items.map((item) => (
            <li key={item.to}>
              <MenuLink item={item} menus={menus} />
            </li>
          ))}
        </ul>
      )}
    </TopNavMenu>
  );
}

function CatalogMenu({ entry, pathname, menus, compact }) {
  return (
    <TopNavMenu
      id={entry.id}
      menus={menus}
      open={menus.openId === entry.id}
      active={isPathWithin(entry.item.to, pathname)}
      placement="bar"
      triggerClassName={compact ? TOP_NAV_BUTTON_COMPACT : undefined}
      trigger={entry.item.label}
    >
      {menus.openId === entry.id && <TopNavCatalogPanel menus={menus} />}
    </TopNavMenu>
  );
}

function HelpMenu({ menus }) {
  const { roleBase } = useActiveRole();
  const primerosPasos = usePrimerosPasos();
  if (!canReadHelp(roleBase)) return null;
  return (
    <TopNavMenu
      id="help"
      menus={menus}
      open={menus.openId === 'help'}
      align="end"
      chevron={false}
      triggerClassName="min-h-11 min-w-11 justify-center px-0"
      trigger={
        <>
          <CircleHelp aria-hidden="true" className="h-5 w-5 shrink-0" />
          <span className="sr-only">Ayuda</span>
        </>
      }
    >
      {primerosPasos.canOpen && (
        <Button
          type="button"
          variant="ghost"
          onClick={() => {
            menus.close();
            primerosPasos.open();
          }}
          className={cn(MENU_ROW, 'h-auto w-full justify-start')}
        >
          Primeros pasos
        </Button>
      )}
      <Link to="/ayuda" onClick={menus.close} className={MENU_ROW}>
        Manual de ayuda
      </Link>
    </TopNavMenu>
  );
}

function UserMenu({ titulo, usuario, menus }) {
  const { logout } = useAuth();
  const { canSwitch, roleBase } = useActiveRole();
  const { canSee: canSeeReleaseNotes, hasUnseen } = useReleaseNotesBadge();
  return (
    <TopNavMenu
      id="user"
      menus={menus}
      open={menus.openId === 'user'}
      align="end"
      chevron={false}
      trigger={
        <>
          <span className="relative flex">
            <UserAvatar usuario={usuario} />
            {hasUnseen && <ReleaseNotesDot />}
          </span>
          <span className="sr-only">{hasUnseen ? 'Mi cuenta, hay novedades sin ver' : 'Mi cuenta'}</span>
        </>
      }
    >
      <div className="px-3 py-2">
        <div className="truncate font-heading text-size-14 font-semibold text-ink">
          {usuario.nombre} {usuario.apellido}
        </div>
        {!canSwitch && <div className="text-size-12 text-ink-faint">{titulo}</div>}
      </div>
      {canSwitch && <RoleSwitcher variant="inline" onNavigate={menus.close} />}
      <div className="mx-1 my-1.5 border-t border-border" />
      <Link to="/perfil" onClick={menus.close} className={MENU_ROW}>
        Mi perfil
      </Link>
      {canSeeReleaseNotes && (
        <Link to="/novedades" onClick={menus.close} className={MENU_ROW}>
          Novedades
          {hasUnseen && (
            <StatusPill tone="highlight" icon={null} className="ml-auto">
              Nueva
            </StatusPill>
          )}
        </Link>
      )}
      {canReadHelp(roleBase) && (
        <Link to="/ayuda" onClick={menus.close} className={MENU_ROW}>
          Ayuda
        </Link>
      )}
      <Button type="button" variant="ghost" size="inline" onClick={logout} className={MENU_ROW}>
        Cerrar sesión
      </Button>
    </TopNavMenu>
  );
}

export function TopNav({ titulo, items, groups, approvalsTo, breakpoint = TOP_NAV_BREAKPOINTS.standard }) {
  const { usuario } = useAuth();
  const { pathname } = useLocation();
  const menus = useTopNavMenus(pathname);
  const entries = buildTopNavEntries(items, groups).filter((entry) => !(approvalsTo && entry.type === 'link' && entry.item.to === approvalsTo));
  const compact = breakpoint.compact;

  return (
    <div className={cn('relative z-30 mx-auto mt-4 hidden min-h-14 w-[calc(100%-2rem)] max-w-[1248px] shrink-0 items-center gap-0.5 rounded-card border border-border bg-surface px-3', breakpoint.barVisible)}>
      <Link
        to={items[0]?.to ?? '/'}
        aria-label="Ir al inicio"
        className="mr-3 shrink-0 rounded-control py-2 focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)"
      >
        <InstitutionBrand layout="horizontal" size="md" className="[&>div:last-child]:hidden" />
      </Link>
      <nav aria-label="Principal" className="flex min-w-0 flex-1 items-center gap-0.5">
        {entries.map((entry) => {
          if (entry.type === 'link') return <BarLink key={entry.id} item={entry.item} compact={compact} />;
          if (entry.type === 'catalog') return <CatalogMenu key={entry.id} entry={entry} pathname={pathname} menus={menus} compact={compact} />;
          return <GroupMenu key={entry.id} entry={entry} pathname={pathname} menus={menus} compact={compact} />;
        })}
      </nav>
      <div className="ml-auto flex shrink-0 items-center gap-1">
        {approvalsTo && <ApprovalsShortcut to={approvalsTo} compact={compact} />}
        <PeopleSearch iconOnly={compact} />
        <ThemeToggle />
        <NotificationBell />
        <HelpMenu menus={menus} />
        {usuario && <UserMenu titulo={titulo} usuario={usuario} menus={menus} />}
      </div>
    </div>
  );
}
