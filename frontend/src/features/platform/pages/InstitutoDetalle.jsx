import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { Building2 } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useInstitutes } from '@/features/platform/hooks/useInstitutes';
import { InstituteAdminsTab } from '@/features/platform/components/InstituteAdminsTab';
import { InstituteDataTab } from '@/features/platform/components/InstituteDataTab';
import { InstituteModulesTab } from '@/features/platform/components/InstituteModulesTab';
import { InstituteHistoryTab } from '@/features/platform/components/InstituteHistoryTab';
import { InstituteCredentialTab } from '@/features/platform/components/InstituteCredentialTab';
import { InstituteFeatureDialog } from '@/features/platform/components/InstituteFeatureDialog';
import { connectionOf, lastSeenText, moduleRowsOf } from '@/features/platform/lib/instituteView';

export function InstitutoDetalle() {
  const { instituteId } = useParams();
  const query = useInstitutes();
  const [change, setChange] = useState(null);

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

  const state = connectionOf(institute);
  const description = `${institute.webAddress} · versión ${institute.appVersion ?? 'sin dato'} · última comunicación: ${lastSeenText(institute)}`;

  return (
    <PageContainer title={institute.name} description={description} action={<StatusPill tone={state.tone} dot>{state.label}</StatusPill>}>
      <Tabs defaultValue="data">
        <TabsList variant="line">
          <TabsTrigger value="data">Datos</TabsTrigger>
          <TabsTrigger value="admins">ADMINs</TabsTrigger>
          <TabsTrigger value="modules">Módulos</TabsTrigger>
          <TabsTrigger value="history">Historial</TabsTrigger>
          <TabsTrigger value="credential">Credencial</TabsTrigger>
        </TabsList>
        <TabsContent value="data" className="pt-4">
          <InstituteDataTab key={`${institute.name}|${institute.webAddress}`} institute={institute} />
        </TabsContent>
        <TabsContent value="admins" className="pt-4">
          <InstituteAdminsTab institute={institute} />
        </TabsContent>
        <TabsContent value="modules" className="pt-4">
          <InstituteModulesTab rows={moduleRowsOf(institute)} onToggle={(code, enabled) => setChange({ code, enabled })} />
        </TabsContent>
        <TabsContent value="history" className="pt-4">
          <InstituteHistoryTab instituteId={institute.id} />
        </TabsContent>
        <TabsContent value="credential" className="pt-4">
          <InstituteCredentialTab institute={institute} />
        </TabsContent>
      </Tabs>
      <InstituteFeatureDialog instituteId={institute.id} change={change} onClose={() => setChange(null)} />
    </PageContainer>
  );
}
