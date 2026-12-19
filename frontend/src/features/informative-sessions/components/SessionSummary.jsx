import { Card } from '@/components/Card';
import { ProgressBar } from '@/components/ProgressBar';
import { StatusPill } from '@/components/StatusPill';
import { ALL_PROGRAMS_LABEL } from '@/features/enrollment';
import { MODALITY_LABELS } from '@/features/informative-sessions/lib/sessionForm';
import { describeSchedule } from '@/features/informative-sessions/lib/sessionSchedule';

function Item({ label, children }) {
  return (
    <div className="min-w-0">
      <dt className="mb-0.5 text-size-12 text-ink-soft">{label}</dt>
      <dd className="font-bold text-ink">{children}</dd>
    </div>
  );
}

export function SessionSummary({ session, programName }) {
  const schedule = describeSchedule(session);
  const limited = session.capacity != null;
  return (
    <Card className="p-4 md:px-5">
      <dl className="grid grid-cols-2 gap-4 md:grid-cols-4">
        <Item label="Fecha">
          {schedule.weekdayLabel} · {schedule.time}
        </Item>
        <Item label="Modalidad">
          <StatusPill tone="neutral" icon={null}>{MODALITY_LABELS[session.modality]}</StatusPill>
          {session.modality === 'IN_PERSON' && session.location && <span className="ml-2 font-semibold">{session.location}</span>}
        </Item>
        <Item label="Carrera">{programName ?? ALL_PROGRAMS_LABEL}</Item>
        <Item label="Lugares">
          <span className="tabular-nums">
            {session.registrationCount}
            <span className="ml-1.5 text-size-13 font-semibold text-ink-soft">{limited ? `de ${session.capacity}` : 'sin tope'}</span>
          </span>
          {limited && (
            <ProgressBar
              className="mt-1.5"
              value={(session.registrationCount / session.capacity) * 100}
              showValue={false}
              ariaLabel="Lugares ocupados"
            />
          )}
        </Item>
      </dl>
    </Card>
  );
}
