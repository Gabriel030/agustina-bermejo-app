import { StatusPill } from '@/components/StatusPill';
import { Card } from '@/components/Card';
import { RoleName } from '@/components/RoleName';
import { HELP_ROLE_LABELS } from '@/features/help/lib/helpTasks';
import { HelpMarkdown } from '@/features/help/components/HelpMarkdown';

export function HelpTaskArticle({ task, headingRef }) {
  return (
    <Card as="article" className="flex min-w-0 flex-col gap-4 p-5">
      <header className="flex flex-col gap-2">
        <h2 ref={headingRef} tabIndex={-1} className="font-heading text-xl font-bold tracking-tight text-ink focus:outline-none">{task.title}</h2>
        <div className="flex flex-wrap items-center gap-1.5">
          <StatusPill tone="accent">{task.sectionLabel}</StatusPill>
          {task.roles.map((role) => (
            <StatusPill key={role}>{HELP_ROLE_LABELS[role] ?? <RoleName code={role.toUpperCase()} />}</StatusPill>
          ))}
          {task.status !== 'publicado' && <StatusPill tone="warning">Borrador</StatusPill>}
        </div>
      </header>
      <HelpMarkdown blocks={task.blocks} />
    </Card>
  );
}
