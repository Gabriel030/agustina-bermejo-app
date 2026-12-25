import { useRef } from 'react';
import { Sparkles } from 'lucide-react';
import { cn } from '@/lib/utils';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { ReleaseNoteItem } from '@/features/release-notes/components/ReleaseNoteItem';
import { formatReleaseDate } from '@/features/release-notes/lib/releaseNotesView';

function noticeTexts(digest) {
  if (digest.single) {
    const [group] = digest.groups;
    return { title: 'Hay una versión nueva', subtitle: `Versión ${group.release} · ${formatReleaseDate(group.date)}` };
  }
  return { title: 'Hay novedades desde tu última visita', subtitle: `Hay ${digest.versionCount} versiones nuevas desde tu última visita.` };
}

function hiddenText(count) {
  return `Y ${count} ${count === 1 ? 'novedad' : 'novedades'} más en «Novedades».`;
}

function NoticeBody({ digest, compact }) {
  return (
    <div className={cn('flex flex-col overflow-y-auto', compact ? 'min-h-0 flex-1' : 'max-h-[50dvh]')}>
      {digest.groups.map((group) => (
        <div key={group.release}>
          {!digest.single && (
            <p className="pt-3 text-size-12 font-bold tracking-wide text-ink-faint uppercase">
              Versión {group.release} · {formatReleaseDate(group.date)}
            </p>
          )}
          <ul>
            {group.notes.map((note) => (
              <ReleaseNoteItem key={note.slug} note={note} className="px-0" />
            ))}
          </ul>
        </div>
      ))}
      {digest.hiddenCount > 0 && <p className="py-2.5 text-size-13-5 text-ink-soft">{hiddenText(digest.hiddenCount)}</p>}
    </div>
  );
}

function NoticeActions({ onSeeAll, onDismiss, dismissRef }) {
  return (
    <>
      <small className="text-center text-size-12 text-ink-faint sm:mr-auto sm:text-left">No te lo volvemos a mostrar.</small>
      <Button type="button" variant="outline" className="min-h-11 md:min-h-0" onClick={onSeeAll}>
        Ver todas las novedades
      </Button>
      <Button ref={dismissRef} type="button" className="min-h-11 md:min-h-0" onClick={onDismiss}>
        Entendido
      </Button>
    </>
  );
}

export function ReleaseNotesModal({ digest, compact, onDismiss, onSeeAll, onCloseAutoFocus }) {
  const dismissRef = useRef(null);
  const { title, subtitle } = noticeTexts(digest);
  const focusDismiss = (event) => {
    event.preventDefault();
    dismissRef.current?.focus();
  };
  const onOpenChange = (open) => {
    if (!open) onDismiss();
  };
  const heading = (
    <div className="flex items-start gap-3 pr-10">
      <span className="flex size-9 shrink-0 items-center justify-center rounded-control bg-accent-soft text-accent-ink">
        <Sparkles aria-hidden="true" className="size-5" />
      </span>
      <div className="flex min-w-0 flex-col gap-0.5">
        {compact ? <SheetTitle className="text-size-18">{title}</SheetTitle> : <DialogTitle className="text-size-18">{title}</DialogTitle>}
        {compact ? <SheetDescription>{subtitle}</SheetDescription> : <DialogDescription>{subtitle}</DialogDescription>}
      </div>
    </div>
  );

  if (compact) {
    return (
      <Sheet open onOpenChange={onOpenChange}>
        <SheetContent side="bottom" className="max-h-[90dvh] overflow-hidden rounded-t-dialog" onOpenAutoFocus={focusDismiss} onCloseAutoFocus={onCloseAutoFocus}>
          <SheetHeader>{heading}</SheetHeader>
          <div className="flex min-h-0 flex-1 flex-col px-4">
            <NoticeBody digest={digest} compact />
          </div>
          <SheetFooter className="flex-col-reverse border-t border-border">
            <NoticeActions onSeeAll={onSeeAll} onDismiss={onDismiss} dismissRef={dismissRef} />
          </SheetFooter>
        </SheetContent>
      </Sheet>
    );
  }

  return (
    <Dialog open onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg" onOpenAutoFocus={focusDismiss} onCloseAutoFocus={onCloseAutoFocus}>
        <DialogHeader>{heading}</DialogHeader>
        <NoticeBody digest={digest} />
        <DialogFooter className="items-center">
          <NoticeActions onSeeAll={onSeeAll} onDismiss={onDismiss} dismissRef={dismissRef} />
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
