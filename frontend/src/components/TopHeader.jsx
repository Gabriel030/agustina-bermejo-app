import { Link } from 'react-router-dom';
import { cn } from '@/lib/utils';
import { Card } from '@/components/Card';
import { MobileMenu } from '@/components/MobileMenu';
import { MobileHelpButton } from '@/components/MobileHelpButton';
import { NotificationBell } from '@/features/notifications';
import { PeopleSearch } from '@/features/people-search';
import { ReleaseNotesDot, useReleaseNotesBadge } from '@/features/release-notes';
import { ThemeToggle } from '@/components/ThemeToggle';
import { InstitutionBrand } from '@/components/InstitutionBrand';
import { useAuth } from '@/context/AuthContext';
import { useActiveRole } from '@/hooks/useActiveRole';
import { TOP_NAV_BREAKPOINTS } from '@/components/topNavBreakpoint';
import { UserAvatar } from '@/components/UserAvatar';

export function TopHeader({ titulo, items, groups, className, showName = true, breakpoint = TOP_NAV_BREAKPOINTS.standard }) {
  const { usuario } = useAuth();
  const { canSwitch } = useActiveRole();
  const { hasUnseen } = useReleaseNotesBadge();

  return (
    <div className={cn('mx-auto w-full max-w-[1280px] shrink-0 px-4 pt-4', className)}>
      <Card className="px-3 py-2">
        <div className="mx-auto flex min-h-11 w-full items-center justify-between gap-2 sm:gap-3">
          <div className="flex min-w-0 items-center gap-2 sm:gap-3">
            <MobileMenu titulo={titulo} items={items} groups={groups} hiddenFrom={breakpoint.mobileHidden} />
            <InstitutionBrand layout="horizontal" className={cn('[&>div:last-child]:hidden', breakpoint.mobileHidden)} />
          </div>

          <div className="flex shrink-0 items-center gap-1.5 sm:gap-3">
            <PeopleSearch iconOnly />
            <ThemeToggle />
            <NotificationBell />
            <MobileHelpButton hiddenFrom={breakpoint.mobileHidden} />
            {usuario && (
              <Link to="/perfil" className="flex min-h-11 items-center gap-2.5 rounded-control transition-opacity hover:opacity-80">
                <span className="relative flex">
                  <UserAvatar usuario={usuario} className="h-9 w-9" />
                  {hasUnseen && <ReleaseNotesDot />}
                </span>
                <div className={cn('hidden', showName && 'sm:block')}>
                  <div className="truncate text-size-13 font-bold leading-tight text-ink">
                    {usuario.nombre} {usuario.apellido}
                  </div>
                  {!canSwitch && <div className="truncate text-size-11 leading-tight text-ink-faint">{titulo}</div>}
                </div>
                <span className="sr-only">{hasUnseen ? 'Mi cuenta, hay novedades sin ver' : 'Mi cuenta'}</span>
              </Link>
            )}
          </div>
        </div>
      </Card>
    </div>
  );
}
