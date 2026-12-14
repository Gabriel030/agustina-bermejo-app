export function CrmNotice({ icon: Icon, tone = 'info', children }) {
  const toneClass = tone === 'warning' ? 'bg-tone-warning-bg text-tone-warning-fg' : 'bg-tone-accent-bg text-tone-accent-fg';
  return (
    <div className={`flex items-start gap-2 rounded-control p-3 text-size-13 ${toneClass}`}>
      <Icon className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
      <div className="flex flex-col gap-2">{children}</div>
    </div>
  );
}
