import { ExamBoardsAttentionCard } from '@/features/workspace/components/ExamBoardsAttentionCard';
import { RoleHome } from '@/features/workspace/pages/RoleHome';
import { DirectorHome } from '@/features/workspace/pages/DirectorHome';
import { AdministrativoHome } from '@/features/workspace/pages/AdministrativoHome';
import { useAdministrativeHomeCards, usePreceptorExamBoardsAttention, usePreceptorHomeCards } from '@/features/workspace/hooks/useStaffHomeCards';
import { useTeacherHomeCards } from '@/features/workspace/hooks/useTeacherHomeCards';
import { useUpcomingEvents } from '@/features/workspace/hooks/useUpcomingEvents';

export function DirectorInicio() {
  return <DirectorHome />;
}

export function AdministrativoInicio() {
  return <AdministrativoHome />;
}

export function SubdirectorInicio() {
  return <RoleHome roleLabel="Subdirector" riskRole="subdirector" cards={useAdministrativeHomeCards('subdirector')} upcoming={useUpcomingEvents('subdirector')} />;
}

export function PreceptorInicio() {
  const examBoards = usePreceptorExamBoardsAttention();
  return (
    <RoleHome
      roleLabel="Preceptor"
      riskRole="preceptor"
      cards={usePreceptorHomeCards()}
      upcoming={useUpcomingEvents('preceptor')}
      highlightUrgent={false}
      showNews
      attention={<ExamBoardsAttentionCard boards={examBoards} to="/preceptor/mesas-de-examen" />}
    />
  );
}

export function DocenteInicio() {
  return <RoleHome roleLabel="Docente" cards={useTeacherHomeCards()} upcoming={useUpcomingEvents('docente')} highlightUrgent={false} showAllCards showNews />;
}
