import { RoleHome } from '@/features/workspace/pages/RoleHome';
import { useAdministrativeHomeCards, useDirectorHomeCards } from '@/features/workspace/hooks/useStaffHomeCards';
import { useUpcomingEvents } from '@/features/workspace/hooks/useUpcomingEvents';

export function DirectorInicio() {
  return <RoleHome roleLabel="Director" cards={useDirectorHomeCards()} upcoming={useUpcomingEvents('director')} />;
}

export function AdministrativoInicio() {
  return <RoleHome roleLabel="Administrativo" cards={useAdministrativeHomeCards('administrativo')} upcoming={useUpcomingEvents('administrativo')} />;
}

export function SubdirectorInicio() {
  return <RoleHome roleLabel="Subdirector" cards={useAdministrativeHomeCards('subdirector')} upcoming={useUpcomingEvents('subdirector')} />;
}
