import { useState } from 'react';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { AniosLectivosSection } from '@/features/academic-structure/components/AniosLectivosSection';
import { usePrograms } from '@/features/academic-structure/hooks/usePrograms';

export function DirectorAniosLectivos() {
  const { data: programs, isLoading, isError, error, refetch } = usePrograms();
  const [pickedId, setPickedId] = useState(null);
  const activeId = pickedId ?? (programs?.[0] ? String(programs[0].id) : null);

  return (
    <PageContainer title="Años lectivos" description="Cómo se cobra la matrícula de cada carrera y qué bloquea si no se paga.">
      {isLoading ? (
        <Skeleton rows={2} />
      ) : isError ? (
        <LoadErrorState error={error} resource="las carreras" onRetry={refetch} />
      ) : !programs?.length ? (
        <EmptyState title="Sin carreras" description="Cargá una carrera para configurar el cobro de sus años lectivos." />
      ) : (
        <div className="flex flex-col gap-4">
          <KpiSegmentedGroup label="Carrera">
            {programs.map((program) => (
              <KpiFilterChip
                key={program.id}
                variant="segmented"
                label={program.name}
                pressed={String(program.id) === activeId}
                onClick={() => setPickedId(String(program.id))}
              />
            ))}
          </KpiSegmentedGroup>
          <AniosLectivosSection key={activeId} programId={activeId} canEdit />
        </div>
      )}
    </PageContainer>
  );
}
