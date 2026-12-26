import { useParams } from 'react-router-dom';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { SyllabusProgramScreen } from '@/features/academic-structure/components/syllabus/SyllabusProgramScreen';
import { useCourse, useCourseSubjects } from '@/features/academic-structure/hooks/useCourses';
import { syllabusOwner } from '@/features/academic-structure/lib/syllabus';
import { useMyPermissions } from '@/hooks/useMyPermissions';

export function CourseSubjectSyllabusPage() {
  const { courseId, courseSubjectId } = useParams();
  const owner = syllabusOwner('course-subject', courseSubjectId);
  const courseQuery = useCourse(courseId);
  const modulesQuery = useCourseSubjects(courseId);
  const { permissionCodes, isLoading: loadingPermissions } = useMyPermissions();

  if (loadingPermissions || courseQuery.isLoading || modulesQuery.isLoading) return <Skeleton className="h-96 w-full" />;

  const courseModule = (modulesQuery.data ?? []).find((candidate) => String(candidate.id) === String(courseSubjectId));

  if (courseQuery.isError || modulesQuery.isError || !courseQuery.data || !courseModule) {
    return (
      <PageContainer title="Programa del módulo">
        <LoadErrorState
          error={courseQuery.error ?? modulesQuery.error}
          onRetry={() => {
            courseQuery.refetch();
            modulesQuery.refetch();
          }}
          resource="el módulo del curso"
          distinguishForbidden
        />
      </PageContainer>
    );
  }

  return (
    <PageContainer title="Programa del módulo" description={`${courseQuery.data.name} · ${courseModule.name}`}>
      <SyllabusProgramScreen owner={owner} canManage={permissionCodes?.has(owner.permission) ?? false} />
    </PageContainer>
  );
}
