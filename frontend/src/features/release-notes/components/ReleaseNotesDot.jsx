import { cn } from '@/lib/utils';

export function ReleaseNotesDot({ className }) {
  return <span aria-hidden="true" data-testid="release-notes-dot" className={cn('absolute -top-0.5 -right-0.5 size-2.5 rounded-full border-2 border-surface bg-highlight', className)} />;
}
