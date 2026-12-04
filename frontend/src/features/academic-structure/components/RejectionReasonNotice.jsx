import { Notice } from '@/components/Notice';

export function RejectionReasonNotice({ cycle, reason, title = 'Motivo del rechazo', hint }) {
  const text = reason ?? (cycle?.status === 'REJECTED' ? cycle.rejectionReason : null);
  if (!text) return null;

  return (
    <Notice tone="danger" className="px-4 py-3">
      <p className="text-size-12 font-medium uppercase tracking-wide text-danger">{title}</p>
      <p className="mt-0.5 text-size-13 text-ink">{text}</p>
      {hint && <p className="mt-1 text-size-12 text-ink-faint">{hint}</p>}
    </Notice>
  );
}
