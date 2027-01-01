import { Info } from 'lucide-react';
import { cn } from '@/lib/utils';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';

const TONES = {
  info: 'size-5 text-ink-soft hover:text-ink',
  warning: 'size-8 bg-warning-bg font-bold text-warning',
};

export function InfoTip({ children, label = 'Más información', tone = 'info', className }) {
  return (
    <Popover>
      <PopoverTrigger asChild>
        <button
          type="button"
          aria-label={label}
          className={cn(
            'relative inline-flex shrink-0 max-md:before:absolute max-md:before:-inset-3 items-center justify-center rounded-full focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)',
            TONES[tone],
            className,
          )}
        >
          {tone === 'warning' ? <span aria-hidden="true">!</span> : <Info className="size-3.5" />}
        </button>
      </PopoverTrigger>
      <PopoverContent className="w-64 bg-dialog-bg p-3 text-xs text-ink-soft text-pretty">{children}</PopoverContent>
    </Popover>
  );
}
