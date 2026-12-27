import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Building2, TriangleAlert } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Notice } from '@/components/Notice';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { stateOf } from '@/features/platform/lib/instanceHealth';
import { useInstitutes } from '@/features/platform/hooks/useInstitutes';
import { InstituteAdminsTab } from '@/features/platform/components/InstituteAdminsTab';
import { InstituteBrandingTab } from '@/features/platform/components/InstituteBrandingTab';
import { PendingChangesBar } from '@/features/platform/components/PendingChangesBar';
import { useInstituteDraft } from '@/features/platform/hooks/useInstituteDraft';
import { InstituteDataTab } from '@/features/platform/components/InstituteDataTab';
import { InstituteModulesTab } from '@/features/platform/components/InstituteModulesTab';
import { InstituteHealthTab } from '@/features/platform/components/InstituteHealthTab';
import { InstituteMetricsTab } from '@/features/platform/components/InstituteMetricsTab';
import { InstituteHistoryTab } from '@/features/platform/components/InstituteHistoryTab';
import { InstituteCredentialTab } from '@/features/platform/components/InstituteCredentialTab';
import { InstituteFeatureDialog } from '@/features/platform/components/InstituteFeatureDialog';
import { ENVIRONMENT_LABELS, PLATFORM_BASE_PATH, connectionOf, lastSeenText, moduleRowsOf, siblingInstitute } from '@/features/platform/lib/instituteView';

function InstituteDetail({ institute, institutes }) {
  const [change, setChange] = useState(null);
  const draft = useInstituteDraft(institute);
  const state = connectionOf(institute);
  const description = `${institute.webAddress} · versión ${institute.appVersion ?? 'sin dato'} · última comunicación: ${lastSeenText(institute)}`;
  const sibling = siblingInstitute(institutes, institute);

  return (
    <PageContainer title={institute.name} description={description} action={<StatusPill tone={state.tone} dot>{state.label}</StatusPill>}>
      {institute.connectionState === 'OFFLINE' && (
        <Notice tone="warning" icon={TriangleAlert} title="El instituto está sin conexión" role="status">
          Los cambios quedan pendientes y se aplican cuando vuelva.
        </Notice>
      )}
      {sibling && (
        <Link to={`${PLATFORM_BASE_PATH}/institutos/${sibling.id}`} className="inline-flex min-h-11 items-center text-size-13 font-semibold text-primary hover:underline">
          También registrado en {ENVIRONMENT_LABELS[sibling.environment]}
        </Link>
      )}
      <Tabs defaultValue="data">
        <TabsList variant="line">
          <TabsTrigger value="data">Datos</TabsTrigger>
          <TabsTrigger value="admins">ADMINs</TabsTrigger>
          <TabsTrigger value="branding">Logos</TabsTrigger>
          <TabsTrigger value="modules">Módulos</TabsTrigger>
          <TabsTrigger value="health">Salud</TabsTrigger>
          <TabsTrigger value="metrics">Métricas</TabsTrigger>
          <TabsTrigger value="history">Historial</TabsTrigger>
          <TabsTrigger value="credential">Credencial</TabsTrigger>
        </TabsList>
        <TabsContent value="data" className="pt-4">
          <InstituteDataTab draft={draft} />
        </TabsContent>
        <TabsContent value="admins" className="pt-4">
          <InstituteAdminsTab institute={institute} />
        </TabsContent>
        <TabsContent value="branding" className="pt-4">
          <InstituteBrandingTab institute={institute} draft={draft} />
        </TabsContent>
        <TabsContent value="modules" className="pt-4">
          <InstituteModulesTab rows={moduleRowsOf(institute)} onToggle={(code, enabled) => setChange({ code, enabled })} />
        </TabsContent>
        <TabsContent value="health" className="pt-4">
          <InstituteHealthTab instituteId={institute.id} />
        </TabsContent>
        <TabsContent value="metrics" className="pt-4">
          <InstituteMetricsTab instituteId={institute.id} healthState={stateOf(institute)} />
        </TabsContent>
        <TabsContent value="history" className="pt-4">
          <InstituteHistoryTab instituteId={institute.id} />
        </TabsContent>
        <TabsContent value="credential" className="pt-4">
          <InstituteCredentialTab institute={institute} />
        </TabsContent>
      </Tabs>
      <PendingChangesBar draft={draft} />
      <InstituteFeatureDialog instituteId={institute.id} change={change} onClose={() => setChange(null)} />
    </PageContainer>
  );
}

export function InstitutoDetalle() {
  const { instituteId } = useParams();
  const query = useInstitutes();

  if (query.isLoading) {
    return (
      <PageContainer title="Instituto">
        <Skeleton className="h-40 w-full" aria-label="Cargando instituto" />
      </PageContainer>
    );
  }
  if (query.isError) {
    return (
      <PageContainer title="Instituto">
        <LoadErrorState error={query.error} onRetry={query.refetch} resource="el instituto" />
      </PageContainer>
    );
  }
  const institute = (query.data ?? []).find((item) => String(item.id) === instituteId);
  if (!institute) {
    return (
      <PageContainer title="Instituto">
        <Card className="p-12">
          <EmptyState icon={Building2} title="No encontramos ese instituto" description="Volvé al listado y elegí otro." />
        </Card>
      </PageContainer>
    );
  }

  return <InstituteDetail key={institute.id} institute={institute} institutes={query.data ?? []} />;
}
