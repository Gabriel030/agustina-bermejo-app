import { useParams } from 'react-router-dom';
import { useMyModules } from '@/hooks/useMyModules';
import { InscripcionWizard } from '@/features/enrollment/components/InscripcionWizard';
import {
  usePrograma,
  useProgramaPricing,
  useOpenProgramCohorts,
} from '@/features/enrollment/hooks/useCatalogo';

// Página completa (no modal, feedback explícito del usuario) del wizard de
// inscripción a una carrera — mismo patrón de página fina que DetalleCarrera.
export function InscripcionCarrera() {
  const { id } = useParams();
  const { billingEnabled } = useMyModules();
  const { data: programa, isLoading, isError } = usePrograma(id);
  const { data: pricing } = useProgramaPricing(id, { enabled: billingEnabled });
  const { data: cohorts } = useOpenProgramCohorts(id);

  if (isError) {
    return <div className="p-6 text-size-14 text-danger">No pudimos cargar la carrera. Probá recargar la página.</div>;
  }
  if (isLoading || !programa) {
    return <div className="p-6 text-size-14 text-ink-faint">Cargando…</div>;
  }

  return (
    <InscripcionWizard
      tipo="carrera"
      target={{ id: programa.id, name: programa.name }}
      cohorts={cohorts}
      pricing={pricing}
      volverA={`/catalogo/carreras/${id}`}
    />
  );
}
