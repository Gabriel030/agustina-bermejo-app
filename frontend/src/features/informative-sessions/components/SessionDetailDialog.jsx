import { Info } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Notice } from '@/components/Notice';
import { ALL_PROGRAMS_LABEL } from '@/features/enrollment';
import { SessionOverlay } from '@/features/informative-sessions/components/SessionOverlay';
import { MODALITY_LABELS } from '@/features/informative-sessions/lib/sessionForm';
import { describeSchedule } from '@/features/informative-sessions/lib/sessionSchedule';

export function SessionDetailDialog({ session, programName, onClose }) {
  const schedule = describeSchedule(session);
  const place = session.modality === 'IN_PERSON' && session.location ? session.location : MODALITY_LABELS[session.modality];
  const capacity = session.capacity == null ? 'sin tope' : `de ${session.capacity}`;
  return (
    <SessionOverlay
      title={session.title}
      description={session.status === 'CANCELLED' ? 'Reunión cancelada' : 'Reunión realizada'}
      onRequestClose={onClose}
    >
      <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2.5 text-size-14">
        <dt className="text-size-13 text-ink-soft">Fecha</dt>
        <dd className="font-semibold tabular-nums text-ink">
          {schedule.weekdayLabel} · {schedule.time}
        </dd>
        <dt className="text-size-13 text-ink-soft">Modalidad</dt>
        <dd className="font-semibold text-ink">{place}</dd>
        <dt className="text-size-13 text-ink-soft">Carrera</dt>
        <dd className="font-semibold text-ink">{programName ?? ALL_PROGRAMS_LABEL}</dd>
        <dt className="text-size-13 text-ink-soft">Inscriptos</dt>
        <dd className="font-semibold tabular-nums text-ink">
          {session.registrationCount} {capacity}
        </dd>
      </dl>
      <Notice className="flex items-center gap-2">
        <Info className="size-4 shrink-0" aria-hidden="true" />
        Esta reunión ya no se puede editar.
      </Notice>
      <div className="flex justify-end">
        <Button type="button" variant="outline" onClick={onClose}>
          Cerrar
        </Button>
      </div>
    </SessionOverlay>
  );
}
