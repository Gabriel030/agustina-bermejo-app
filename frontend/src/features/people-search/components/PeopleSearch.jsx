import { useCallback, useEffect, useRef, useState } from 'react';
import { ArrowLeft, SearchIcon } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogClose, DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog';
import { Popover, PopoverAnchor, PopoverContent } from '@/components/ui/popover';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { cn } from '@/lib/utils';
import { usePeopleSearchAccess } from '../hooks/usePeopleSearchAccess';
import { PeopleSearchPanel } from './PeopleSearchPanel';

const SHORTCUT_HINT = 'Ctrl K';
const DESKTOP_QUERY = '(min-width: 768px)';

function isShortcut(event) {
  return (event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k';
}

function ScreenSearch({ open, onOpenChange, roleBase, onClose }) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent
        showCloseButton={false}
        className="top-0 left-0 block h-dvh w-full max-w-none translate-x-0 translate-y-0 gap-0 overflow-y-auto rounded-none p-0 sm:max-w-none"
      >
        <DialogTitle className="sr-only">Buscar persona</DialogTitle>
        <DialogDescription className="sr-only">Nombre, apellido, DNI o legajo</DialogDescription>
        <PeopleSearchPanel
          screen
          roleBase={roleBase}
          onClose={onClose}
          closeButton={
            <DialogClose asChild>
              <Button type="button" variant="ghost" size="icon" aria-label="Cerrar búsqueda" className="-ml-2 size-11 shrink-0">
                <ArrowLeft aria-hidden="true" className="size-5" />
              </Button>
            </DialogClose>
          }
        />
      </DialogContent>
    </Dialog>
  );
}

export function PeopleSearch({ iconOnly = false, className }) {
  const { canSearch } = usePeopleSearchAccess();
  const { roleBase } = useActiveRole();
  const isDesktop = useMediaQuery(DESKTOP_QUERY);
  const [open, setOpen] = useState(false);
  const wrapperRef = useRef(null);
  const close = useCallback(() => setOpen(false), []);

  useEffect(() => {
    if (!canSearch) return undefined;
    const onKeyDown = (event) => {
      if (!isShortcut(event) || !wrapperRef.current || wrapperRef.current.offsetParent === null) return;
      event.preventDefault();
      setOpen((current) => !current);
    };
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [canSearch]);

  if (!canSearch) return null;

  const wide = 'max-xl:hidden';
  const compact = iconOnly ? '' : 'xl:hidden';

  return (
    <div ref={wrapperRef} className={cn('flex shrink-0 items-center', className)}>
      <Popover open={open && isDesktop} onOpenChange={setOpen}>
        <PopoverAnchor asChild>
          <div className="flex items-center">
            {!iconOnly && (
              <Button
                type="button"
                variant="outline"
                onClick={() => setOpen(true)}
                aria-label="Buscar persona"
                aria-keyshortcuts="Control+K Meta+K"
                className={cn('h-11 w-60 justify-start gap-2 px-2.5 font-normal text-ink-faint', wide)}
              >
                <SearchIcon aria-hidden="true" className="size-4" />
                <span className="flex-1 text-left text-size-14">Buscar persona</span>
                <kbd className="rounded-control border border-border px-1.5 text-size-12 text-ink-faint">{SHORTCUT_HINT}</kbd>
              </Button>
            )}
            <Button
              type="button"
              variant="ghost"
              size="icon"
              onClick={() => setOpen(true)}
              aria-label="Buscar persona"
              className={cn('size-11 text-ink', compact)}
            >
              <SearchIcon aria-hidden="true" className="size-[18px]" />
            </Button>
          </div>
        </PopoverAnchor>
        <PopoverContent align="end" sideOffset={-48} className="w-[440px] max-w-[calc(100vw-2rem)] gap-0 p-0">
          <PeopleSearchPanel roleBase={roleBase} onClose={close} />
        </PopoverContent>
      </Popover>
      {!isDesktop && <ScreenSearch open={open} onOpenChange={setOpen} roleBase={roleBase} onClose={close} />}
    </div>
  );
}
