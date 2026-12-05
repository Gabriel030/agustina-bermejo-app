import { useParams } from 'react-router-dom';
import { Breadcrumb } from '@/components/Breadcrumb';
import { PageContainer } from '@/components/PageContainer';
import { useCicloSecciones, useCycle, describeSection } from '@/features/academic-structure';
import { DirectorGradeGrid } from '../components/DirectorGradeGrid';

export function DirectorSectionGrades() {
  const { cycleId, sectionId } = useParams();
  const { data: cycle } = useCycle(cycleId);
  const { data: sections } = useCicloSecciones(cycleId);
  const kind = cycle?.courseId ? 'COURSE' : 'PROGRAM';
  const offeringName = cycle?.courseId ? cycle.courseName : cycle?.programName;
  const offeringPath = cycle?.courseId ? `/director/oferta-academica/cursos/${cycle.courseId}` : `/director/oferta-academica/carreras/${cycle?.programId}`;
  const section = sections?.find((candidate) => String(candidate.id) === String(sectionId));
  const breadcrumb = [
    { label: 'Oferta académica', to: '/director/oferta-academica' },
    ...(cycle
      ? [
          { label: offeringName, to: offeringPath },
          { label: cycle.termName, to: `/director/oferta-academica/ciclos/${cycleId}/comisiones/${sectionId}/inscriptos` },
          { label: 'Notas' },
        ]
      : []),
  ];

  return (
    <PageContainer className="gap-3 md:gap-6" title="Notas de la comisión" description={section && describeSection(section)}>
      <Breadcrumb items={breadcrumb} />
      {cycle && <DirectorGradeGrid sectionId={sectionId} kind={kind} />}
    </PageContainer>
  );
}
