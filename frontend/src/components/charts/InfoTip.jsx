import { Info } from 'lucide-react';
import { cn } from '@/lib/utils';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';

export function InfoTip({ children, label = 'Más información', className }) {
  return (
    <Popover>
      <PopoverTrigger asChild>
        <button
          type="button"
          aria-label={label}
          className={cn(
            'relative inline-flex size-5 shrink-0 max-md:before:absolute max-md:before:-inset-3 max-md:before:content-[""] items-center justify-center rounded-full text-ink-soft hover:text-ink focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)',
            className,
          )}
        >
          <Info className="size-3.5" />
        </button>
      </PopoverTrigger>
      <PopoverContent collisionPadding={16} className="w-64 max-w-[min(256px,calc(100vw-32px))] bg-dialog-bg p-3 text-xs text-ink-soft text-pretty">{children}</PopoverContent>
    </Popover>
  );
}
