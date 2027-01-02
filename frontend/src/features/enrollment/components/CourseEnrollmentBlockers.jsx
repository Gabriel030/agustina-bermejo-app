import { Link, useLocation } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { useScreenLink } from '@/hooks/useScreenLink';

function useReturnState() {
  const { pathname, search } = useLocation();
  return { from: { to: `${pathname}${search}`, label: 'Volver a la inscripción' } };
}

export function NoModulesBlocker({ courseId }) {
  const screenLink = useScreenLink();
  const state = useReturnState();
  const path = screenLink('gestion-academica/cursos/:id', `gestion-academica/cursos/${courseId}?agregar=modulo`);
  return (
    <EmptyState
      title="Este curso no tiene módulos activos"
      description={path
        ? 'Para inscribir hace falta cargar al menos un módulo.'
        : 'Para inscribir hace falta al menos un módulo. Lo carga quien administra los cursos: pedíselo a Dirección o Administración.'}
      action={path && (
        <Button asChild variant="outline">
          <Link to={path} state={state}>Cargar módulos</Link>
        </Button>
      )}
    />
  );
}

export function SectionsBlocker({ courseId, modules }) {
  const screenLink = useScreenLink();
  const state = useReturnState();
  const empty = modules.filter((module) => module.sections.length === 0);
  const full = modules.filter((module) => module.sections.length > 1 && module.sections.every((section) => section.full));
  if (!empty.length && !full.length) return null;
  const path = screenLink('oferta-academica/nuevo-ciclo', `oferta-academica/nuevo-ciclo?courseId=${courseId}`);
  return (
    <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border pt-3">
      <p className="text-size-12 text-ink-faint">
        {`Falta una comisión disponible en: ${[...empty, ...full].map((module) => module.name).join(', ')}.`}
        {!path && ' La abre Preceptoría o Dirección.'}
      </p>
      {path && (
        <Button asChild variant="outline" size="sm">
          <Link to={path} state={state}>Abrir comisión</Link>
        </Button>
      )}
    </div>
  );
}
