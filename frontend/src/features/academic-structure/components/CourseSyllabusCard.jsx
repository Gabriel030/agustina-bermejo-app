import { useState } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { FichaCard } from '@/features/academic-structure/components/OfferingFicha';
import { useCourseSubjects } from '@/features/academic-structure/hooks/useCourses';
import { EDIT_LOCK_HINT_ID } from '@/features/academic-structure/lib/editLock';
import { PanelModulo } from '@/features/academic-structure/pages/PanelModulo';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyPermissions } from '@/hooks/useMyPermissions';

const PROGRAM_ROLES = ['director', 'administrativo', 'subdirector'];
const RULES_ROLES = ['director', 'subdirector'];

export function CourseSyllabusCard({ courseId, locked }) {
  const { roleBase } = useActiveRole();
  const { permissionCodes } = useMyPermissions();
  const { data: modules, isLoading, isError, error, refetch } = useCourseSubjects(courseId);
  const location = useLocation();
  const [searchParams, setSearchParams] = useSearchParams();
  const [panelOpen, setPanelOpen] = useState(() => searchParams.get('agregar') === 'modulo');

  function closePanel() {
    setPanelOpen(false);
    if (!searchParams.has('agregar')) return;
    const next = new URLSearchParams(searchParams);
    next.delete('agregar');
    setSearchParams(next, { replace: true, state: location.state });
  }

  const unavailable = isError && !modules;
  const sorted = [...(modules ?? [])].sort((a, b) => (a.sortOrder ?? 999) - (b.sortOrder ?? 999));
  const canAdd = permissionCodes?.has('academicstructure.manage_courses') ?? false;
  const canOpenProgram = PROGRAM_ROLES.includes(roleBase) && (permissionCodes?.has('academicstructure.manage_subjects') ?? false);
  const canOpenRules = RULES_ROLES.includes(roleBase) && (permissionCodes?.has('evaluation.read_evaluation_settings') ?? false);
  const lockProps = locked ? { disabled: true, 'aria-describedby': EDIT_LOCK_HINT_ID } : {};

  const addButton = canAdd && (
    <Button variant="outline" size="sm" onClick={() => setPanelOpen(true)} {...lockProps}>
      <Plus className="mr-1.5 h-3.5 w-3.5" />
      Agregar módulo
    </Button>
  );

  return (
    <FichaCard title="Temario">
      {isLoading ? (
        <Skeleton rows={3} />
      ) : unavailable ? (
        <LoadErrorState error={error} onRetry={refetch} resource="el temario" />
      ) : sorted.length === 0 ? (
        <EmptyState
          title="Sin módulos"
          description={canAdd ? 'Agregá módulos para construir el temario del curso.' : 'Este curso todavía no tiene temario.'}
          action={addButton || null}
        />
      ) : (
        <>
          {addButton && <div className="flex justify-end">{addButton}</div>}
          <ul className="flex flex-col divide-y divide-border">
            {sorted.map((module) => (
              <li key={module.id} className="flex flex-wrap items-center gap-3 py-3">
                {module.sortOrder != null && (
                  <span className="w-5 shrink-0 text-center text-size-12 font-bold text-ink-faint">{module.sortOrder}</span>
                )}
                <div className="min-w-0 flex-1">
                  <span className="block truncate text-size-14 font-medium text-ink">{module.name}</span>
                  {module.weeklyWorkload != null && (
                    <span className="text-size-12 text-ink-faint">{module.weeklyWorkload} hs/semana</span>
                  )}
                </div>
                {module.status === 'INACTIVE' && <StatusPill tone="neutral">Inactivo</StatusPill>}
                {canOpenProgram && (locked ? (
                  <Button variant="outline" size="sm" {...lockProps}>Programa</Button>
                ) : (
                  <Button variant="outline" size="sm" asChild>
                    <Link to={`/gestion-academica/cursos/${courseId}/modulos/${module.id}/programa`}>Programa</Link>
                  </Button>
                ))}
              </li>
            ))}
          </ul>
        </>
      )}
      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border pt-3">
        <div>
          <b className="text-size-13 text-ink">Reglas de aprobación</b>
          <p className="text-size-12 text-ink-faint">No son por curso: se asignan al temario o a la comisión.</p>
        </div>
        {canOpenRules ? (
          <Link to={"/reglas-de-aprobacion"} className="inline-flex min-h-11 items-center text-size-13 font-semibold text-primary md:min-h-0">
            Abrir<span className="sr-only"> Reglas de aprobación</span>
          </Link>
        ) : (
          <span className="text-size-12 text-ink-faint">Las define Dirección</span>
        )}
      </div>
      {canAdd && <PanelModulo open={panelOpen} onClose={closePanel} courseId={courseId} />}
    </FichaCard>
  );
}
