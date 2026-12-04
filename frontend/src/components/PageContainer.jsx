import { ArrowLeft } from 'lucide-react';
import { Link } from 'react-router-dom';
import { PageTitle } from '@/components/PageTitle';
import { cn } from '@/lib/utils';

const ANCHO_MAXIMO = 'max-w-[1248px]';

export function PageContainer({ children, className, title, titleHelp, description, action, back, titleProps }) {
  const heading = title && <PageTitle {...titleProps}>{title}</PageTitle>;
  return (
    <div className={cn('mx-auto flex min-w-0 w-full flex-1 flex-col gap-6', ANCHO_MAXIMO, className)}>
      {back && (
        <nav aria-label="Ruta">
          <Link to={back.to} className="inline-flex min-h-11 w-fit items-center gap-1.5 text-size-13 font-semibold text-primary hover:underline">
            <ArrowLeft className="size-4" aria-hidden="true" />
            {back.label}
          </Link>
        </nav>
      )}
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
