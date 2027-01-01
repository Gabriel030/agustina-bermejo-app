import { GraduationCap } from 'lucide-react';
import { Link, useParams } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { useMyModules } from '@/hooks/useMyModules';
import { InscripcionWizard } from '@/features/enrollment/components/InscripcionWizard';
import { useCurso, useCursoPricing } from '@/features/enrollment/hooks/useCatalogo';

export function InscripcionCurso() {
  const { id } = useParams();
  const { billingEnabled } = useMyModules();
  const { data: curso, isLoading, isError, refetch } = useCurso(id);
  const { data: pricing } = useCursoPricing(id, { enabled: billingEnabled });

  if (isError) {
    return <div className="p-6 text-size-14 text-danger">No pudimos cargar el curso. Probá recargar la página.</div>;
  }
  if (isLoading || !curso) {
    return <div className="p-6 text-size-14 text-ink-faint">Cargando…</div>;
  }

  if (curso.openEditions?.length === 0) {
    return (
      <PageContainer>
        <EmptyState
          icon={GraduationCap}
          title="No hay comisiones con inscripción abierta"
          description="La inscripción la abre la Administración o la Dirección del instituto. Consultá en Secretaría cuándo se abre la próxima."
          action={<Button asChild variant="outline"><Link to={`/catalogo/cursos/${id}`}>Volver al curso</Link></Button>}
        />
      </PageContainer>
    );
  }

  return (
    <InscripcionWizard
      tipo="curso"
      target={{ id: curso.id, name: curso.name }}
      pricing={pricing}
      cursoLleno={curso.full === true}
      editions={curso.openEditions}
      onEditionUnavailable={refetch}
      volverA={`/catalogo/cursos/${id}`}
    />
  );
}
