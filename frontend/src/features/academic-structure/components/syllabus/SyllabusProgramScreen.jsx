import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { useSyllabusProgram } from '@/features/academic-structure/hooks/useSyllabusProgram';
import { SyllabusProgramEditor } from './SyllabusProgramEditor';

export function SyllabusProgramScreen({ owner, canManage }) {
  const program = useSyllabusProgram(owner, canManage);

  if (program.view.isLoading) return <Skeleton className="h-96 w-full" />;

  if (program.view.isError || !program.syllabus) {
    return <LoadErrorState error={program.view.error} onRetry={program.view.refetch} resource="el programa" distinguishForbidden />;
  }

  return <SyllabusProgramEditor key={program.sourceKey} owner={owner} canManage={canManage} program={program} />;
}
