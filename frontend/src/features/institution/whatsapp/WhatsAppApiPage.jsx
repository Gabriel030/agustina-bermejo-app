import { useState } from 'react';
import { Lock } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { GlassCard } from '@/components/GlassCard';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { TabCount } from '@/components/TabCount';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { TooltipProvider } from '@/components/ui/tooltip';
import { useAuth } from '@/context/AuthContext';
import { WhatsAppApiSettingDialog } from './WhatsAppApiSettingDialog';
import { WhatsAppHistoryPanel } from './WhatsAppHistoryPanel';
import { WhatsAppStatusCard } from './WhatsAppStatusCard';
import { WhatsAppStats } from './WhatsAppStats';
import { WhatsAppTemplatesPanel } from './WhatsAppTemplatesPanel';
import { useWhatsAppAudit, useWhatsAppMessageTemplates, useWhatsAppSetting, useWhatsAppTemplateMappings } from './useWhatsApp';
import { approvedCount, whatsAppChanges } from './whatsAppApi';

function LoadingWhatsApp() {
  return (
    <div className="flex flex-col gap-4" aria-busy="true" aria-label="Cargando WhatsApp">
      <GlassCard className="flex items-center gap-4 p-5">
        <Skeleton className="size-12" />
        <div className="flex flex-1 flex-col gap-2">
          <Skeleton className="h-6 w-48 max-w-full" />
          <Skeleton className="h-4 w-3/5" />
        </div>
        <Skeleton className="h-5 w-9" />
      </GlassCard>
      <div className="grid grid-cols-2 gap-4">
        {[0, 1].map((item) => (
          <GlassCard key={item} className="flex flex-col gap-2 p-5">
            <Skeleton className="h-3.5 w-1/2" />
            <Skeleton className="h-7 w-2/5" />
          </GlassCard>
        ))}
      </div>
      <GlassCard className="flex flex-col gap-3 p-3">
        <Skeleton className="h-11" />
        <Skeleton className="h-12" />
        <Skeleton className="h-12" />
      </GlassCard>
    </div>
  );
}

function ForbiddenWhatsApp() {
  return (
    <GlassCard role="alert" className="py-10">
      <EmptyState icon={<Lock className="mx-auto size-6 text-ink-faint" aria-hidden="true" />} title="No tenés permiso para ver esto." description="Si lo necesitás, pedí que te habiliten el permiso." />
    </GlassCard>
  );
}

function WhatsAppContent({ setting, readOnly, onRefresh }) {
  const [tab, setTab] = useState('templates');
  const [changing, setChanging] = useState(false);
  const mappings = useWhatsAppTemplateMappings();
  const messageTemplates = useWhatsAppMessageTemplates();
  const audit = useWhatsAppAudit();
  const approvedTemplates = mappings.data ? approvedCount(mappings.data) : null;
  const historyCount = audit.data ? whatsAppChanges(audit.data.content).length : null;

  return (
    <TooltipProvider>
      <WhatsAppStatusCard setting={setting} readOnly={readOnly} approvedTemplates={approvedTemplates} onToggle={() => setChanging(true)} />
      <WhatsAppStats dailyLimit={setting.dailyLimit} approvedTemplates={approvedTemplates} totalTemplates={mappings.data?.length ?? 0} />
      <Tabs value={tab} onValueChange={setTab} className="gap-4">
        <TabsList variant="line">
          <TabsTrigger value="templates">
            Plantillas
            <TabCount count={mappings.data?.length} />
          </TabsTrigger>
          <TabsTrigger value="history">
            Historial
            <TabCount count={historyCount} />
          </TabsTrigger>
        </TabsList>
        <TabsContent value="templates">
          <WhatsAppTemplatesPanel query={mappings} messageTemplates={messageTemplates.data} />
        </TabsContent>
        <TabsContent value="history">
          <WhatsAppHistoryPanel query={audit} />
        </TabsContent>
      </Tabs>
      {changing && (
        <WhatsAppApiSettingDialog setting={setting} approvedTemplates={approvedTemplates} onClose={() => setChanging(false)} onRefresh={onRefresh} />
      )}
    </TooltipProvider>
  );
}

export function WhatsAppApiPage() {
  const { usuario } = useAuth();
  const query = useWhatsAppSetting();
  const readOnly = usuario?.roles?.includes('DIRECTOR') !== true;
  const forbidden = query.isError && query.error?.status === 403;

  return (
    <PageContainer title="WhatsApp por API">
      {query.isPending && <LoadingWhatsApp />}
      {forbidden && <ForbiddenWhatsApp />}
      {query.isError && !forbidden && <LoadErrorState error={query.error} onRetry={() => query.refetch()} resource="WhatsApp" />}
      {query.data && <WhatsAppContent setting={query.data} readOnly={readOnly} onRefresh={() => query.refetch()} />}
    </PageContainer>
  );
}
