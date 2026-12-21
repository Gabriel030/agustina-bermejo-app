import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CircleHelp } from 'lucide-react';
import { cn } from '@/lib/utils';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog';
import { DRAWER_ROW } from '@/components/MobileDrawerLevel';
import { canReadHelp } from '@/lib/helpAccess';
import { useActiveRole } from '@/hooks/useActiveRole';
import { usePrimerosPasos } from '@/features/onboarding';

export function MobileHelpButton({ hiddenFrom }) {
  const [open, setOpen] = useState(false);
  const { roleBase } = useActiveRole();
  const primerosPasos = usePrimerosPasos();
  if (!canReadHelp(roleBase)) return null;
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button
          type="button"
          variant="outline"
          size="icon"
          aria-label="Ayuda"
          aria-haspopup="dialog"
          className={cn('h-11 w-11 rounded-card bg-surface text-ink-faint hover:bg-muted', hiddenFrom)}
        >
          <CircleHelp aria-hidden="true" className="size-[17px]" />
        </Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Ayuda</DialogTitle>
        </DialogHeader>
        {primerosPasos.canOpen && (
          <Button
            type="button"
            variant="ghost"
            onClick={() => {
              setOpen(false);
              primerosPasos.open();
            }}
            className={cn(DRAWER_ROW, 'h-auto w-full justify-start')}
          >
            Primeros pasos
          </Button>
        )}
        <Link to="/ayuda" onClick={() => setOpen(false)} className={DRAWER_ROW}>
          Manual de ayuda
        </Link>
      </DialogContent>
    </Dialog>
  );
}
