import { useId } from 'react';
import { Link } from 'react-router-dom';
import { EyeOff } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';

export function CatalogEnrollAction({ onEnroll, disabled, reason, reasonTone = 'muted', onRetry }) {
  const reasonId = useId();
  const toneClass = reasonTone === 'warning' ? 'text-warning' : 'text-ink-faint';
  return (
    <div className="flex w-full flex-col items-end gap-1.5 md:w-auto">
      <Button
        onClick={onEnroll}
        disabled={disabled}
        aria-describedby={reason ? reasonId : undefined}
        variant="primary"
        className="w-full px-6 py-5 text-size-13-5 md:w-auto"
      >
        Inscribirme
      </Button>
      {reason && (
        <p id={reasonId} className={`text-size-12 font-medium ${toneClass}`}>
          {reason}
        </p>
      )}
      {onRetry && (
        <Button variant="outline" size="sm" onClick={onRetry}>
          Reintentar
        </Button>
      )}
    </div>
  );
}

export function CatalogViewerNotice({ text, to, linkLabel }) {
  return (
    <div className="flex w-full flex-col items-start gap-1.5 md:w-auto md:items-end">
      <p className="text-size-14 font-semibold text-ink">{text}</p>
      {to && (
        <Button asChild variant="outline" size="sm">
          <Link to={to}>{linkLabel}</Link>
        </Button>
      )}
    </div>
  );
}

export function CatalogViewerAction({ viewer, previewText, notices, enrollAction }) {
  if (viewer.loading) return <Skeleton className="h-11 w-full md:w-40" />;
  const notice = viewer.state === 'PREVIEW' ? { text: previewText } : notices[viewer.state];
  if (notice) return <CatalogViewerNotice text={notice.text} to={notice.to} linkLabel={notice.linkLabel} />;
  return enrollAction;
}

export function CatalogDetailLayout({ backTo, title, summary, action, hiddenNotice, children }) {
  return (
    <PageContainer title={title} description={summary} action={action} back={{ to: backTo, label: 'Catálogo' }}>
      {hiddenNotice && (
        <Notice tone="warning" role="status" className="flex items-center gap-2 border border-warning/40 px-4 py-3 text-size-14 font-semibold">
          <EyeOff className="size-4 shrink-0 text-warning" aria-hidden="true" />
          {hiddenNotice}
        </Notice>
      )}

      <div className="aspect-video w-full rounded-card bg-primary/20 flex items-center justify-center">
        <span className="text-size-14 font-semibold text-ink-faint">Video introductorio próximamente</span>
      </div>

      {children}
    </PageContainer>
  );
}

export function CatalogDetailLoading() {
  return (
    <PageContainer>
      <Skeleton className="h-9 w-72" />
      <Skeleton className="h-48" />
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <Skeleton className="h-24" />
        <Skeleton className="h-24" />
        <Skeleton className="h-24" />
      </div>
    </PageContainer>
  );
}

export function CatalogDetailLoadError({ error, onRetry, resource, backTo }) {
  return (
    <PageContainer>
      <LoadErrorState error={error} onRetry={onRetry} resource={resource} backTo={backTo} backLabel="el catálogo" />
    </PageContainer>
  );
}
