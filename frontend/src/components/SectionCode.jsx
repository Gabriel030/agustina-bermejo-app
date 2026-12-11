import { cn } from '@/lib/utils';

export function SectionCode({ code, className }) {
  if (!code) return null;
  return (
    <span className={cn('font-semibold tabular-nums text-ink-faint', className)} data-testid="section-code">
      {code}
    </span>
  );
}
