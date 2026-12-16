import { BackLink } from '@/components/BackLink';
import { Breadcrumb } from '@/components/Breadcrumb';
import { PageTitle } from '@/components/PageTitle';
import { cn } from '@/lib/utils';

const ANCHO_MAXIMO = 'max-w-[1248px]';

export function PageContainer({ children, className, title, titleHelp, description, action, back, breadcrumb, titleProps }) {
  const heading = title && <PageTitle {...titleProps}>{title}</PageTitle>;
  return (
    <div className={cn('mx-auto flex min-w-0 w-full flex-1 flex-col gap-6', ANCHO_MAXIMO, className)}>
      {back && <BackLink to={back.to} label={back.label} />}
      {breadcrumb?.length > 1 && <Breadcrumb items={breadcrumb} />}
      {(title || description || action) && (
        <div className="flex flex-wrap items-start justify-between gap-3 sm:items-center">
          {(title || description) && (
            <div className="flex min-w-0 flex-col gap-0.5">
              {title && titleHelp ? (
                <div className="flex items-center gap-2">
                  {heading}
                  {titleHelp}
                </div>
              ) : (
                heading
              )}
              {description && <p className="text-pretty text-sm text-ink-soft">{description}</p>}
            </div>
          )}
          {action}
        </div>
      )}
      {children}
    </div>
  );
}
