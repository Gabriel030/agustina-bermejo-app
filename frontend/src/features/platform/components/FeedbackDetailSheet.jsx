import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { DescriptionList } from '@/components/DescriptionList';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { FeedbackAttachments } from '@/features/platform/components/FeedbackAttachments';
import { FeedbackNotes } from '@/features/platform/components/FeedbackNotes';
import { FeedbackReporterMail } from '@/features/platform/components/FeedbackReporterMail';
import { FeedbackStatusActions } from '@/features/platform/components/FeedbackStatusActions';
import { usePlatformFeedbackDetail } from '@/features/platform/hooks/usePlatformFeedbackDetail';
import { feedbackEnvironmentLabel, feedbackRoleLabel, feedbackStatusLabel, feedbackStatusTone, formatFeedbackMoment } from '@/features/platform/lib/feedbackInbox';

const THEMES = { light: 'Claro', dark: 'Oscuro' };

function contextLine(context) {
  return [
    context.viewport,
    `${context.dpr}x`,
    context.pwa ? 'App instalada' : 'Navegador',
    THEMES[context.theme] ?? context.theme,
    context.online ? 'Con conexión' : 'Sin conexión',
    context.browser,
  ].join(' · ');
}

function errorsOf(recentErrors) {
  if (!recentErrors.length) return <span className="text-ink-faint">Sin errores recientes</span>;
  return (
    <ul className="flex flex-col gap-1">
      {recentErrors.map((error) => (
        <li key={`${error.at}-${error.requestId}`}>
          <span className="tabular-nums">{formatFeedbackMoment(error.at)}</span> · {error.name}: {error.message}
          <span className="block text-size-12 text-ink-faint tabular-nums">
            {error.scope} · {error.status} · {error.code} · {error.requestId}
          </span>
        </li>
      ))}
    </ul>
  );
}

function detailItemsOf(detail) {
  return [
    {
      label: 'Remitente',
      value: (
        <span className="flex flex-col gap-1">
          <span>{detail.reporterName}</span>
          <FeedbackReporterMail email={detail.reporterEmail} />
        </span>
      ),
    },
    {
      label: 'Pantalla',
      value: detail.aboutScreen ? (
        <span className="flex flex-col">
          <span>{detail.screenName}</span>
          <span className="text-size-12 text-ink-faint">{detail.screenPattern}</span>
        </span>
      ) : (
        <span className="text-ink-faint">Comentario general</span>
      ),
    },
    { label: 'Instituto', value: `${detail.instituteName} · ${feedbackEnvironmentLabel(detail.environment)}` },
    { label: 'Rol', value: feedbackRoleLabel(detail.activeRole) },
    { label: 'Enviado', value: formatFeedbackMoment(detail.submittedAt), className: 'tabular-nums' },
    { label: 'Contexto', value: contextLine(detail.clientContext) },
    { label: 'Versiones', value: `Aplicación ${detail.appVersion} · Servidor ${detail.backendVersion}`, className: 'tabular-nums' },
    { label: 'Errores', value: errorsOf(detail.recentErrors) },
  ];
}

function FeedbackDetailBody({ item, query }) {
  if (query.isLoading) {
    return (
      <div aria-busy="true" aria-label="Cargando" className="flex flex-col gap-3 px-4 pb-6">
        <Skeleton className="h-16 w-full rounded-card" />
        <Skeleton className="h-40 w-full rounded-card" />
      </div>
    );
  }
  if (query.isError) {
    return <LoadErrorState bare error={query.error} onRetry={query.refetch} resource="el detalle" />;
  }
  const detail = query.data;
  return (
    <div className="flex flex-col gap-4 px-4 pb-6">
      <p className="text-size-14 leading-relaxed whitespace-pre-wrap [overflow-wrap:anywhere]">{detail.detail}</p>
      <FeedbackAttachments feedbackId={item.id} attachments={detail.attachments} />
      <DescriptionList items={detailItemsOf(detail)} />
      <FeedbackStatusActions feedbackId={item.id} status={detail.status} />
      <FeedbackNotes feedbackId={item.id} notes={detail.notes} />
    </div>
  );
}

export function FeedbackDetailSheet({ item, onClose }) {
  const query = usePlatformFeedbackDetail(item?.id);
  const status = query.data?.status ?? item?.status;

  return (
    <Sheet open={Boolean(item)} onOpenChange={(open) => !open && onClose()}>
      <SheetContent side="right" className="w-full overflow-y-auto sm:max-w-xl">
        {item && (
          <>
            <SheetHeader>
              <SheetTitle>{item.title}</SheetTitle>
              <StatusPill tone={feedbackStatusTone(status)} className="self-start">{feedbackStatusLabel(status)}</StatusPill>
              <SheetDescription className="sr-only">Detalle del feedback</SheetDescription>
            </SheetHeader>
            <FeedbackDetailBody item={item} query={query} />
          </>
        )}
      </SheetContent>
    </Sheet>
  );
}
