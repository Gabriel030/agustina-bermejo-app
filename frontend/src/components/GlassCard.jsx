import { cn } from '@/lib/utils';

export function GlassCard({ className, interactive = false, ...props }) {
  return (
    <div
      className={cn(
        'rounded-card border border-border bg-surface shadow-card',
        interactive &&
          'cursor-pointer transition-[transform,border-color,box-shadow] duration-(--dur-fast) ease-standard hover:translate-y-(--card-lift-y) hover:border-brand/40',
        className,
      )}
      {...props}
    />
  );
}
