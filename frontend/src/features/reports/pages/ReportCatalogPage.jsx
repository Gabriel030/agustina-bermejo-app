import { Lock } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { ReportCategoryCard } from '@/features/reports/components/ReportCategoryCard';
import { useReportCatalog } from '@/features/reports/hooks/useReportCatalog';

function ReportCatalogLoading() {
  return (
    <div role="status" aria-label="Cargando reportes" className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
      <Skeleton className="h-64 w-full" />
      <Skeleton className="h-64 w-full" />
      <Skeleton className="h-40 w-full" />
      <Skeleton className="h-40 w-full" />
    </div>
  );
}

function ReportCatalogForbidden() {
  return (
    <Card role="alert" className="flex flex-col p-12">
      <EmptyState icon={Lock} title="No tenés permiso para ver los reportes" description="Pedile acceso a Dirección." />
    </Card>
  );
}

export function ReportCatalogPage() {
  const catalog = useReportCatalog();

  function renderBody() {
    if (catalog.isPending) return <ReportCatalogLoading />;
    if (catalog.error?.status === 403) return <ReportCatalogForbidden />;
    if (catalog.isError) {
      return (
        <Notice tone="danger" role="alert" className="flex flex-wrap items-center gap-3 px-4 py-3">
          <span className="min-w-0 flex-1">No pudimos cargar los reportes. Probá de nuevo.</span>
          <Button type="button" variant="outline" onClick={() => catalog.refetch()}>
            Reintentar
          </Button>
        </Notice>
      );
    }
    return (
      <div className="grid grid-cols-1 items-start gap-4 md:grid-cols-2 lg:grid-cols-3">
        {catalog.data.categories.map((category) => (
          <ReportCategoryCard key={category.category} category={category} />
        ))}
      </div>
    );
  }

  return (
    <PageContainer title="Reportes" description="Elegí un reporte y exportalo en PDF o planilla.">
      {renderBody()}
    </PageContainer>
  );
}
