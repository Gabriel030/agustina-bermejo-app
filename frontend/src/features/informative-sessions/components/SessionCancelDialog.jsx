import { Info, TriangleAlert } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Notice } from '@/components/Notice';
import { describeSchedule } from '@/features/informative-sessions/lib/sessionSchedule';

function NoticeWithIcon({ icon: Icon, ...props }) {
  return (
    <Notice className="flex items-start gap-2" {...props}>
      <Icon className="mt-px size-4 shrink-0" aria-hidden="true" />
      <span>{props.children}</span>
    </Notice>
  );
}

export function SessionCancelDialog({ session, hasUnsavedChanges, pending, errorMessage, onConfirm, onClose }) {
  const schedule = describeSchedule(session);
  const count = session.registrationCount;
  return (
    <ConfirmActionDialog
      open
      onOpenChange={(next) => !next && onClose()}
      title="¿Cancelar esta reunión?"
      description={`${session.title} · ${schedule.weekdayLabel}, ${schedule.time}`}
      confirmLabel="Cancelar reunión"
      cancelLabel="Volver"
      pending={pending}
      onConfirm={onConfirm}
    >
      <div className="flex flex-col gap-3">
        {count > 0 ? (
          <>
            <div className="flex items-center gap-3.5 rounded-card border border-border px-4 py-3.5">
              <span className="font-heading text-size-greeting leading-none font-bold tabular-nums text-highlight-ink">{count}</span>
              <span className="text-size-13 text-ink-soft">
                <b className="block text-size-14 text-ink">{count === 1 ? 'persona con lugar reservado' : 'personas con lugar reservado'}</b>
                Dejan de tener lugar en esta reunión.
              </span>
            </div>
            <NoticeWithIcon icon={TriangleAlert} tone="warning">
              No se envía aviso automático. Avisales por otro medio.
            </NoticeWithIcon>
          </>
        ) : (
          <NoticeWithIcon icon={Info}>Nadie reservó lugar todavía.</NoticeWithIcon>
        )}
        {hasUnsavedChanges && (
          <NoticeWithIcon icon={Info}>Tenés cambios sin guardar en el formulario; se descartan.</NoticeWithIcon>
        )}
        <p className="text-size-12 text-ink-soft">
          La reunión deja de verse para el alumnado y queda en «Canceladas». No se puede deshacer.
        </p>
        {errorMessage && (
          <Notice tone="danger" role="alert">
            {errorMessage}
          </Notice>
        )}
      </div>
    </ConfirmActionDialog>
  );
}
