import { Ban, Check, Minus } from 'lucide-react';
import { StatusPill } from '@/components/StatusPill';

export function SavedStatePill({ canceled, saved }) {
  if (canceled) {
    return (
      <StatusPill tone="danger" icon={Ban}>
        Clase cancelada
      </StatusPill>
    );
  }
  if (saved) {
    return (
      <StatusPill tone="success" icon={Check}>
        Asistencia guardada
      </StatusPill>
    );
  }
  return (
    <StatusPill tone="neutral" icon={Minus}>
      Sin tomar todavía
    </StatusPill>
  );
}

const BANNER_TONES = {
  danger: 'border-danger bg-danger-bg text-danger-ink',
  neutral: 'border-border bg-neutral-bg text-neutral-ink',
};

export function AttendanceBanner({ tone, icon: Icon, role = 'status', children, action }) {
  return (
    <div role={role} className={`flex flex-wrap items-center gap-x-3 gap-y-2 rounded-card border px-4 py-3 text-size-13 font-semibold ${BANNER_TONES[tone]}`}>
      <Icon className="size-4 shrink-0" aria-hidden="true" />
      <span className="min-w-0 flex-1 basis-56">{children}</span>
      {action}
    </div>
  );
}
