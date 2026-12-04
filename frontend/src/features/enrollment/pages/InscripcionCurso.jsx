import { useParams } from 'react-router-dom';
import { useMyModules } from '@/hooks/useMyModules';
import { InscripcionWizard } from '@/features/enrollment/components/InscripcionWizard';
import { useCurso, useCursoPricing } from '@/features/enrollment/hooks/useCatalogo';

export function InscripcionCurso() {
  const { id } = useParams();
  const { billingEnabled } = useMyModules();
  const { data: curso, isLoading, isError } = useCurso(id);
  const { data: pricing } = useCursoPricing(id, { enabled: billingEnabled });

  if (isError) {
    return <div className="p-6 text-size-14 text-danger">No pudimos cargar el curso. Probá recargar la página.</div>;
  }
  if (isLoading || !curso) {
    return <div className="p-6 text-size-14 text-ink-faint">Cargando…</div>;
  }

  return (
    <InscripcionWizard
      tipo="curso"
      target={{ id: curso.id, name: curso.name }}
      pricing={pricing}
      cursoLleno={curso.full === true}
      volverA={`/catalogo/cursos/${id}`}
    />
  );
}
