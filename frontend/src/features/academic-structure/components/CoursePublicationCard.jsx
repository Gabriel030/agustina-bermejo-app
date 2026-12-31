import { useState } from 'react';
import { Globe, GlobeOff, Power, PowerOff } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { FichaCard } from '@/features/academic-structure/components/OfferingFicha';
import { OfferingImageCard } from '@/features/academic-structure/components/OfferingImageCard';
import {
  useActivateCourse,
  useDeactivateCourse,
  useSetCourseCatalogVisibility,
} from '@/features/academic-structure/hooks/useCourses';
import { EDIT_LOCK_HINT_ID } from '@/features/academic-structure/lib/editLock';
import { useMyPermissions } from '@/hooks/useMyPermissions';

const DANGER_BUTTON = 'text-danger hover:border-danger/50 hover:text-danger';

function Row({ title, detail, children }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border pt-3">
      <div>
        <b className="text-size-13 text-ink">{title}</b>
        <p className="text-size-12 text-ink-faint">{detail}</p>
      </div>
      {children}
    </div>
  );
}

export function CoursePublicationCard({ courseId, course, locked }) {
  const { permissionCodes } = useMyPermissions();
  const deactivate = useDeactivateCourse();
  const activate = useActivateCourse();
  const setVisibility = useSetCourseCatalogVisibility();
  const [confirming, setConfirming] = useState(null);

  const canChangeStatus = permissionCodes?.has('academicstructure.change_course_status') ?? false;
  const canChangeVisibility = permissionCodes?.has('academicstructure.change_catalog_visibility') ?? false;
  const active = course.status !== 'INACTIVE';
  const published = !!course.visibleInCatalog;
  const lockProps = locked ? { disabled: true, 'aria-describedby': EDIT_LOCK_HINT_ID } : {};

  async function toggleCatalog() {
    try {
      await setVisibility.mutateAsync({ id: courseId, visible: !published });
      toast.success(
        published
          ? 'El curso fue retirado del catálogo. Los alumnos actuales no se ven afectados.'
          : 'El curso ahora aparece en el catálogo de inscripciones'
      );
      setConfirming(null);
    } catch {
      toast.error('No se pudo cambiar la visibilidad en el catálogo.');
    }
  }

  async function toggleStatus() {
    try {
      await (active ? deactivate : activate).mutateAsync(courseId);
      toast.success(active ? 'Curso desactivado' : 'Curso activado');
      setConfirming(null);
    } catch {
      toast.error('No se pudo cambiar el estado del curso.');
    }
  }

  return (
    <FichaCard title="Publicación">
      <OfferingImageCard
        resource="courses"
        id={courseId}
        imageUrl={course.imageUrl}
        permission="academicstructure.manage_courses"
        embedded
        disabled={locked}
        describedBy={locked ? EDIT_LOCK_HINT_ID : undefined}
      />
      <Row title="Catálogo" detail={published ? 'El curso aparece en el catálogo de inscripciones.' : 'El curso no aparece en el catálogo.'}>
        {canChangeVisibility && (
          <Button
            variant="outline"
            size="sm"
            className={published ? DANGER_BUTTON : undefined}
            loading={setVisibility.isPending}
            onClick={() => (published ? setConfirming('retire') : toggleCatalog())}
            {...lockProps}
          >
            {published ? <GlobeOff className="mr-1.5 h-3.5 w-3.5" /> : <Globe className="mr-1.5 h-3.5 w-3.5" />}
            {published ? 'Retirar del catálogo' : 'Publicar en catálogo'}
          </Button>
        )}
      </Row>
      <Row title="Estado" detail={active ? 'El curso está activo.' : 'El curso está inactivo; se puede volver a activar.'}>
        {canChangeStatus && (
          <Button
            variant="outline"
            size="sm"
            className={active ? DANGER_BUTTON : undefined}
            loading={deactivate.isPending || activate.isPending}
            onClick={() => (active ? setConfirming('deactivate') : toggleStatus())}
            {...lockProps}
          >
            {active ? <PowerOff className="mr-1.5 h-3.5 w-3.5" /> : <Power className="mr-1.5 h-3.5 w-3.5" />}
            {active ? 'Desactivar' : 'Activar'}
          </Button>
        )}
      </Row>
      <ConfirmActionDialog
        open={confirming === 'deactivate'}
        onOpenChange={(open) => !open && setConfirming(null)}
        title="Desactivar curso"
        description="El curso va a quedar inactivo. Podés volver a activarlo más adelante."
        confirmLabel="Desactivar"
        pending={deactivate.isPending}
        onConfirm={toggleStatus}
      />
      <ConfirmActionDialog
        open={confirming === 'retire'}
        onOpenChange={(open) => !open && setConfirming(null)}
        title="Retirar del catálogo"
        description="El curso deja de aparecer en el catálogo de inscripciones. Los alumnos actuales no se ven afectados."
        confirmLabel="Retirar"
        pending={setVisibility.isPending}
        onConfirm={toggleCatalog}
      />
    </FichaCard>
  );
}
