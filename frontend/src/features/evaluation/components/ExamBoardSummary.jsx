import { GlassCard } from '@/components/GlassCard';
import { Notice } from '@/components/Notice';

export function ExamBoardSummary({ rows, errorMessage }) {
  return (
    <div className="flex flex-col gap-4">
      <GlassCard className="p-4 sm:p-6">
        <dl className="grid gap-x-6 gap-y-3 sm:grid-cols-[12rem_1fr]">
          {rows.map((row) => (
            <div key={row.key} className="contents">
              <dt className="text-size-13 font-medium text-ink-faint">{row.label}</dt>
              <dd className="text-size-14 text-ink">{row.value}</dd>
            </div>
          ))}
        </dl>
      </GlassCard>
      {errorMessage && (
        <Notice tone="danger" role="alert">
          {errorMessage}
        </Notice>
      )}
    </div>
  );
}
