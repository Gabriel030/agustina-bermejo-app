import { useRef, useState } from 'react';
import { Button } from '@/components/ui/button';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { cn } from '@/lib/utils';

export function PopoverMark({ slot, label, icon: Icon, className, children }) {
  const [open, setOpen] = useState(false);
  const pinned = useRef(false);

  const handleOpenChange = (next) => {
    if (next) return;
    pinned.current = false;
    setOpen(false);
  };

  const handleClick = (event) => {
    event.preventDefault();
    pinned.current = !pinned.current;
    setOpen(pinned.current);
  };

  return (
    <Popover open={open} onOpenChange={handleOpenChange}>
      <PopoverTrigger asChild>
        <Button
          type="button"
          variant="ghost"
          size="icon-xs"
          data-slot={slot}
          aria-label={label}
          onClick={handleClick}
          onPointerEnter={(event) => event.pointerType === 'mouse' && setOpen(true)}
          onPointerLeave={(event) => event.pointerType === 'mouse' && !pinned.current && setOpen(false)}
          className={cn('rounded-full bg-tone-accent-bg text-tone-accent-fg hover:bg-tone-accent-bg hover:text-tone-accent-fg', className)}
        >
          <Icon className="size-3.5" aria-hidden="true" />
        </Button>
      </PopoverTrigger>
      <PopoverContent side="bottom" align="start" className="w-auto gap-0.5 px-3 py-2 text-size-12-5 font-semibold">
        {children}
      </PopoverContent>
    </Popover>
  );
}
