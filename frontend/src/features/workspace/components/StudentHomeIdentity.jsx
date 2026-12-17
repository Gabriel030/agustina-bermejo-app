import { CheckCircle2 } from 'lucide-react';
import { Card } from '@/components/Card';
import { PageTitle } from '@/components/PageTitle';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';

function initialsOf(firstName, lastName) {
  return `${firstName?.[0] ?? ''}${lastName?.[0] ?? ''}`.toUpperCase();
}

export function StudentHomeIdentity({ user, program, regularityView, paymentsUpToDate = false, isLoading }) {
  if (isLoading) {
    return (
      <Card className="p-5" role="status" aria-busy="true">
        <span className="sr-only">Cargando tus datos</span>
        <Skeleton className="h-12 w-3/5" />
      </Card>
    );
  }

  const details = [program?.studentId && `Legajo N° ${program.studentId}`, program?.programName].filter(Boolean).join(' · ');

  return (
    <Card className="flex flex-col gap-4 p-5 sm:flex-row sm:items-center sm:justify-between">
      <div className="flex min-w-0 items-center gap-3.5">
        <div
          aria-hidden="true"
          className="flex h-12 w-12 shrink-0 items-center justify-center rounded-control bg-primary font-heading text-size-16 font-bold text-on-accent"
        >
          {initialsOf(user?.nombre, user?.apellido)}
        </div>
        <div className="min-w-0">
          <PageTitle>
            {user?.nombre} {user?.apellido}
          </PageTitle>
          {details && <div className="text-size-13 text-ink-faint">{details}</div>}
        </div>
      </div>
      {(regularityView || paymentsUpToDate) && (
        <div className="flex flex-wrap items-center gap-2">
          {regularityView && (
            <StatusPill tone={regularityView.tone}>
              {regularityView.tone === 'success' && <CheckCircle2 className="h-3 w-3" aria-hidden="true" />}
              {regularityView.label}
            </StatusPill>
          )}
          {paymentsUpToDate && (
            <StatusPill tone="success" icon={CheckCircle2}>
              Pagos al día
            </StatusPill>
          )}
        </div>
      )}
    </Card>
  );
}
