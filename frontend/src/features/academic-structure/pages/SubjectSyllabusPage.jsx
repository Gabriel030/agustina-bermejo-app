import { useParams } from 'react-router-dom';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { SyllabusProgramScreen } from '@/features/academic-structure/components/syllabus/SyllabusProgramScreen';
import { useSubject } from '@/features/academic-structure/hooks/useSubjects';
import { syllabusOwner } from '@/features/academic-structure/lib/syllabus';
import { useMyPermissions } from '@/hooks/useMyPermissions';

export function SubjectSyllabusPage() {
  const { id } = useParams();
  const owner = syllabusOwner('subject', id);
  const subjectQuery = useSubject(id);
  const { permissionCodes, isLoading: loadingPermissions } = useMyPermissions();

  if (loadingPermissions || subjectQuery.isLoading) return <Skeleton className="h-96 w-full" />;

  if (subjectQuery.isError || !subjectQuery.data) {
    return (
      <PageContainer title="Programa de la materia">
        <LoadErrorState error={subjectQuery.error} onRetry={subjectQuery.refetch} resource="la materia" distinguishForbidden />
      </PageContainer>
    );
  }

  return (
    <PageContainer title={subjectQuery.data.name} description="Programa de la materia">
      <SyllabusProgramScreen owner={owner} canManage={permissionCodes?.has(owner.permission) ?? false} />
    </PageContainer>
  );
}
