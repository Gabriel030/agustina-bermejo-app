import { useRef, useState } from 'react';
import { ChevronRight, MessageSquare } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import { useFeedbackConfig } from '../hooks/useFeedbackConfig';
import { useFeedbackTabPreference } from '../hooks/useFeedbackTabPreference';
import { FeedbackDialog } from './FeedbackDialog';

export function FeedbackTab() {
  const { data: config } = useFeedbackConfig();
  const { minimized, minimize, restore } = useFeedbackTabPreference();
  const [open, setOpen] = useState(false);
  const [capturing, setCapturing] = useState(false);
  const tabRef = useRef(null);

  if (config?.enabled !== true) return null;

  function handleTabClick() {
    if (minimized) restore();
    else setOpen(true);
  }

  return (
    <div
      role="region"
      aria-label="Feedback"
      data-feedback-ui
      className={cn(
        'flex w-7 shrink-0 flex-col items-end justify-center gap-1 pb-15 print:hidden max-md:w-8 max-md:pb-22.5',
        capturing && 'invisible',
      )}
    >
      <Button
        ref={tabRef}
        type="button"
        variant="default"
        aria-haspopup="dialog"
        aria-expanded={open}
        aria-label={minimized ? 'Mostrar feedback' : 'Enviar feedback'}
        onClick={handleTabClick}
        className={cn(
          'h-auto w-full flex-col gap-2 rounded-l-control rounded-r-none border-r-0 border-primary bg-primary text-on-accent',
          minimized ? 'min-h-11 py-2' : 'min-h-27.5 py-3',
        )}
      >
        <MessageSquare className="size-4" aria-hidden="true" />
        {!minimized && <span className="text-size-13 font-semibold [writing-mode:vertical-rl] rotate-180">Feedback</span>}
      </Button>
      {!minimized && (
        <Button type="button" variant="ghost" size="icon-sm" aria-label="Minimizar la etiqueta de feedback" onClick={minimize} className="size-8 text-ink-soft">
          <ChevronRight className="size-3.5" aria-hidden="true" />
        </Button>
      )}
      <FeedbackDialog open={open && !capturing} onOpenChange={setOpen} config={config} returnFocusTo={tabRef} onCapturingChange={setCapturing} />
    </div>
  );
}
