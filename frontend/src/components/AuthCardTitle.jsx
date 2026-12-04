import { PageTitle } from '@/components/PageTitle';
import { cn } from '@/lib/utils';

export function AuthCardTitle({ title, subtitle, className, titleProps }) {
  return (
    <div className={cn('mb-7 text-center', className)}>
      <PageTitle {...titleProps}>{title}</PageTitle>
      {subtitle && <p className="mt-0.5 text-sm text-ink-faint">{subtitle}</p>}
    </div>
  );
}
