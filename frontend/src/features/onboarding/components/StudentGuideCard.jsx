import { ChevronRight } from 'lucide-react';
import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { useMyModules } from '@/hooks/useMyModules';
import { useSaveUiState, useUiState } from '@/features/onboarding/hooks/useUiState';
import { STUDENT_GUIDE_KEY, isGuideDismissed, studentGuideSteps } from '@/features/onboarding/lib/studentGuide';

const UNDO_TOAST_DURATION_MS = 15000;

function GuideStep({ step, position }) {
  return (
    <li className="flex items-center gap-3 rounded-card border border-border bg-surface py-1 pl-3 pr-2 md:flex-col md:items-stretch md:gap-1.5 md:p-3.5">
      <span aria-hidden="true" className="grid size-7 shrink-0 place-items-center rounded-full bg-accent-soft text-size-13 font-bold text-accent-ink">
        {position}
      </span>
      <h3 className="flex-1 font-heading text-size-14 font-semibold text-ink">{step.title}</h3>
      <p className="hidden flex-1 text-size-13 text-ink-soft md:block">{step.text}</p>
      <Button asChild variant="outline" className="min-h-11 md:self-start">
        <Link to={step.to} aria-label={step.cta}>
          <span className="hidden md:inline">{step.cta}</span>
          <ChevronRight aria-hidden="true" className="size-4 md:hidden" />
        </Link>
      </Button>
    </li>
  );
}

function GuideSkeleton() {
  return (
    <Card role="status" aria-busy="true" className="flex flex-col gap-3.5 px-5 pb-5 pt-4">
      <span className="sr-only">Cargando la guía</span>
      <Skeleton className="h-5 w-1/3" />
      <div className="grid grid-cols-1 gap-2 md:grid-cols-3 md:gap-3">
        <Skeleton className="h-20" />
        <Skeleton className="h-20" />
        <Skeleton className="h-20" />
      </div>
    </Card>
  );
}

function focusPageTitle() {
  const title = document.querySelector('h1');
  if (!title) return;
  title.tabIndex = -1;
  title.focus();
}

export function StudentGuideCard() {
  const modules = useMyModules();
  const saved = useUiState(STUDENT_GUIDE_KEY);
  const save = useSaveUiState(STUDENT_GUIDE_KEY);
  if (saved.isPending || (saved.isSuccess && modules.isLoading)) return <GuideSkeleton />;
  if (!saved.isSuccess || isGuideDismissed(saved.data)) return null;

  const steps = studentGuideSteps({ billingEnabled: modules.billingEnabled });

  function undoHide() {
    save.mutate({ dismissed: false });
  }

  function hide() {
    save.mutate(
      { dismissed: true },
      {
        onSuccess: () => {
          toast.success('Ocultaste la guía.', { duration: UNDO_TOAST_DURATION_MS, action: { label: 'Deshacer', onClick: undoHide } });
          focusPageTitle();
        },
      },
    );
  }

  return (
    <Card as="section" aria-labelledby="student-guide-title" className="flex flex-col gap-3.5 px-5 pb-5 pt-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 id="student-guide-title" className="font-heading text-size-16 font-semibold text-ink">
            Empezá por acá
          </h2>
          <p className="text-size-13 text-ink-soft">Tres pasos para dejar tu cuenta lista.</p>
        </div>
        <Button type="button" variant="ghost" className="min-h-11" disabled={save.isPending} onClick={hide}>
          {save.isPending ? 'Ocultando…' : 'Ocultar guía'}
        </Button>
      </div>
      {save.isError && (
        <Notice tone="danger" role="alert">
          No pudimos ocultar la guía. La guía sigue acá: tocá «Ocultar guía» para reintentar.
        </Notice>
      )}
      <ol aria-label="Pasos de la guía" className="m-0 grid list-none grid-cols-1 gap-2 p-0 md:grid-cols-3 md:gap-3">
        {steps.map((step, index) => (
          <GuideStep key={step.id} step={step} position={index + 1} />
        ))}
      </ol>
    </Card>
  );
}
