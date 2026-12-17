import { RoleHome } from '@/features/workspace/pages/RoleHome';
import { useAdministrativeHomeCards, useDirectorHomeCards, usePreceptorHomeCards } from '@/features/workspace/hooks/useStaffHomeCards';
import { useTeacherHomeCards } from '@/features/workspace/hooks/useTeacherHomeCards';
import { useUpcomingEvents } from '@/features/workspace/hooks/useUpcomingEvents';

export function DirectorInicio() {
  return <RoleHome roleLabel="Director" riskRole="director" cards={useDirectorHomeCards()} upcoming={useUpcomingEvents('director')} />;
}

export function AdministrativoInicio() {
  return <RoleHome roleLabel="Administrativo" riskRole="administrativo" cards={useAdministrativeHomeCards('administrativo')} upcoming={useUpcomingEvents('administrativo')} />;
}

export function SubdirectorInicio() {
  return <RoleHome roleLabel="Subdirector" riskRole="subdirector" cards={useAdministrativeHomeCards('subdirector')} upcoming={useUpcomingEvents('subdirector')} />;
}

export function PreceptorInicio() {
  return <RoleHome roleLabel="Preceptor" riskRole="preceptor" cards={usePreceptorHomeCards()} upcoming={useUpcomingEvents('preceptor')} />;
}

export function DocenteInicio() {
  return <RoleHome roleLabel="Docente" cards={useTeacherHomeCards()} upcoming={useUpcomingEvents('docente')} highlightUrgent={false} showAllCards />;
}
