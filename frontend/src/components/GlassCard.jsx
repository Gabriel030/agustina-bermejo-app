import { cn } from '@/lib/utils';

export function GlassCard({ className, interactive = false, ...props }) {
  return (
    <div
      className={cn(
        'rounded-card border border-border bg-surface shadow-card',
        interactive &&
          'cursor-pointer transition-[border-color,box-shadow] duration-(--dur-fast) ease-standard hover:border-primary/40',
        className,
      )}
      {...props}
    />
  );
}
