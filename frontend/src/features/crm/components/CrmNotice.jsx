import { Notice } from '@/components/Notice';

export function CrmNotice({ icon: Icon, tone = 'info', children }) {
  return (
    <Notice tone={tone === 'warning' ? 'warning' : 'accent'} className="flex items-start gap-2">
      <Icon className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
      <div className="flex flex-col gap-2">{children}</div>
    </Notice>
  );
}
