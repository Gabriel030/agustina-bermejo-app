import { Card } from '@/components/Card';
import { VersionsList } from './VersionsList';

function UsageCard({ title, help, text }) {
  return (
    <Card as="section" aria-label={title} className="flex flex-col gap-2 p-4">
      <h2 className="text-size-15 font-bold text-ink">{title}</h2>
      {help && <p className="text-size-12 text-ink-faint">{help}</p>}
      {text && <p className="text-size-13 text-ink-soft">{text}</p>}
    </Card>
  );
}

export function SyllabusAside({ historyHelp, versionRows, disabled, viewBlockedReason, onView, usage }) {
  return (
    <aside className="flex min-w-0 flex-col gap-4 lg:sticky lg:top-4 lg:self-start">
      <VersionsList help={historyHelp} rows={versionRows} disabled={disabled} viewBlockedReason={viewBlockedReason} onView={onView} />
      {usage.kind === 'shared' && (
        <UsageCard title={usage.title} help={usage.help} />
      )}
      {usage.kind === 'own' && <UsageCard title="Programa propio" text={usage.text} />}
    </aside>
  );
}
