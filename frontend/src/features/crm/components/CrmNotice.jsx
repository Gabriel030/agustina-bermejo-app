import { Notice } from '@/components/Notice';

export function CrmNotice({ icon, tone = 'info', children }) {
  return (
    <Notice tone={tone === 'warning' ? 'warning' : 'accent'} icon={icon}>
      <div className="flex flex-col gap-2">{children}</div>
    </Notice>
  );
}
