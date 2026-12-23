import { useState } from 'react';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';
import { ChangesBar } from '@/components/ChangesBar';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { TabCount } from '@/components/TabCount';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useAuth } from '@/context/AuthContext';
import { WhatsAppApiSettingDialog } from './WhatsAppApiSettingDialog';
import { WhatsAppHistoryPanel } from './WhatsAppHistoryPanel';
import { WhatsAppStatusCard } from './WhatsAppStatusCard';
import { WhatsAppStats } from './WhatsAppStats';
import { WhatsAppTemplatesPanel } from './WhatsAppTemplatesPanel';
import { useWhatsAppAudit, useWhatsAppLimitAudit, useWhatsAppSetting, useWhatsAppTemplateMappings } from './useWhatsApp';
import { approvedCount, dailyLimitProblem, pendingDailyLimit, whatsAppHistory } from './whatsAppApi';

function LoadingWhatsApp() {
  return (
    <div className="flex flex-col gap-4" aria-busy="true" aria-label="Cargando WhatsApp">
      <Card className="flex items-center gap-4 p-5">
        <Skeleton className="size-12" />
        <div className="flex flex-1 flex-col gap-2">
          <Skeleton className="h-6 w-48 max-w-full" />
          <Skeleton className="h-4 w-3/5" />
        </div>
        <Skeleton className="h-5 w-9" />
      </Card>
      <div className="grid grid-cols-2 gap-4">
        {[0, 1].map((item) => (
          <Card key={item} className="flex flex-col gap-2 p-5">
            <Skeleton className="h-3.5 w-1/2" />
            <Skeleton className="h-7 w-2/5" />
          </Card>
        ))}
      </div>
      <Card className="flex flex-col gap-3 p-3">
        <Skeleton className="h-11" />
        <Skeleton className="h-12" />
        <Skeleton className="h-12" />
      </Card>
    </div>
  );
}

function ForbiddenWhatsApp() {
  return (
    <Card role="alert" className="py-10">
      <EmptyState variant="forbidden" title="No tenés permiso para ver esto." description="Si lo necesitás, pedí que te habiliten el permiso." />
    </Card>
  );
}

function WhatsAppContent({ setting, readOnly, onRefresh }) {
  const [tab, setTab] = useState('templates');
  const [changing, setChanging] = useState(false);
  const [toggled, setToggled] = useState(false);
  const [limitDraft, setLimitDraft] = useState(null);
  const mappings = useWhatsAppTemplateMappings();
  const audit = useWhatsAppAudit();
  const limitAudit = useWhatsAppLimitAudit();
  const approvedTemplates = mappings.data ? approvedCount(mappings.data) : null;
  const history = whatsAppHistory(audit, limitAudit);
  const historyCount = history?.length ?? null;

  const enabled = setting.enabled !== toggled;
  const nextDailyLimit = pendingDailyLimit(setting, limitDraft);
  const limitInvalid = dailyLimitProblem(limitDraft) !== null;

  return (
    <>
      <WhatsAppStatusCard setting={setting} enabled={enabled} readOnly={readOnly} approvedTemplates={approvedTemplates} onToggle={() => setToggled((value) => !value)} />
      <WhatsAppStats dailyLimit={setting.dailyLimit} draft={limitDraft} onDraftChange={setLimitDraft} readOnly={readOnly} approvedTemplates={approvedTemplates} totalTemplates={mappings.data?.length ?? 0} />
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
          <WhatsAppTemplatesPanel query={mappings} />
        </TabsContent>
        <TabsContent value="history">
          <WhatsAppHistoryPanel query={audit} limitQuery={limitAudit} history={history} />
        </TabsContent>
      </Tabs>
      {!readOnly && (
        <ChangesBar
          changeCount={(toggled ? 1 : 0) + (nextDailyLimit === null ? 0 : 1)}
          info="Los cambios de WhatsApp se aplican al revisarlos y dejar el motivo. Quedan registrados."
          onDiscard={() => {
            setToggled(false);
            setLimitDraft(null);
          }}
          onReview={() => !limitInvalid && setChanging(true)}
        />
      )}
      {changing && (
        <WhatsAppApiSettingDialog
          setting={setting}
          toggled={toggled}
          nextDailyLimit={nextDailyLimit}
          approvedTemplates={approvedTemplates}
          onClose={() => setChanging(false)}
          onToggleSaved={() => setToggled(false)}
          onLimitSaved={() => setLimitDraft(null)}
          onRefresh={onRefresh}
        />
      )}
    </>
  );
}

export function WhatsAppApiPage() {
  const { usuario } = useAuth();
  const query = useWhatsAppSetting();
  const readOnly = usuario?.roles?.includes('DIRECTOR') !== true;
  const forbidden = query.isError && query.error?.status === 403;

  return (
    <PageContainer title="WhatsApp" description="Envío de avisos por WhatsApp Business.">
      {query.isPending && <LoadingWhatsApp />}
      {forbidden && <ForbiddenWhatsApp />}
      {query.isError && !forbidden && <LoadErrorState error={query.error} onRetry={() => query.refetch()} resource="WhatsApp" />}
      {query.data && <WhatsAppContent setting={query.data} readOnly={readOnly} onRefresh={() => query.refetch()} />}
    </PageContainer>
  );
}
