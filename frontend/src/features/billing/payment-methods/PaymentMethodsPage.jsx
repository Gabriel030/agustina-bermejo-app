import { useState } from 'react';
import { Card } from '@/components/Card';
import { ChangesBar } from '@/components/ChangesBar';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useAuth } from '@/context/AuthContext';
import { PaymentMethodsAuditTab } from './PaymentMethodsAuditTab';
import { PaymentMethodsTab } from './PaymentMethodsTab';
import { SettingChangeDialog } from './SettingChangeDialog';
import { pendingChanges, toSettingEntries } from './paymentMethods';
import { useInstituteSettings } from './useInstituteSettings';

function LoadingSettings() {
  return (
    <Card className="flex flex-col gap-5 p-5" aria-busy="true" aria-label="Cargando medios de pago">
      {[0, 1, 2, 3].map((item) => (
        <div key={item} className="flex items-center gap-3">
          <Skeleton className="size-10" />
          <Skeleton className="h-5 flex-1" />
          <Skeleton className="h-6 w-10" />
        </div>
      ))}
    </Card>
  );
}

function SettingsContent({ settings, isDirector, onRefresh }) {
  const [tab, setTab] = useState('methods');
  const [drafts, setDrafts] = useState({});
  const [reviewing, setReviewing] = useState(false);
  const entries = toSettingEntries(settings);
  const changes = pendingChanges(entries, drafts);

  function toggle(key) {
    const entry = [...entries.methods, entries.notifications].find((item) => item.key === key);
    const next = !(drafts[key] ?? entry.enabled);
    setDrafts((current) => {
      const { [key]: _removed, ...rest } = current;
      return next === entry.enabled ? rest : { ...rest, [key]: next };
    });
  }

  function discard() {
    setDrafts({});
  }

  function saved() {
    setDrafts({});
    setReviewing(false);
  }

  return (
    <Tabs value={tab} onValueChange={setTab} className="gap-4">
      {isDirector && (
        <TabsList variant="line">
          <TabsTrigger value="methods">Medios</TabsTrigger>
          <TabsTrigger value="audit">Historial de cambios</TabsTrigger>
        </TabsList>
      )}
      <TabsContent value="methods" className="flex flex-col gap-4">
        <PaymentMethodsTab entries={entries} drafts={drafts} readOnly={!isDirector} onToggle={toggle} />
        {isDirector && (
          <ChangesBar
            changeCount={changes.length}
            info="Primero revisás qué cambia y después guardás con un motivo."
            reviewLabel="Guardar"
            onDiscard={discard}
            onReview={() => setReviewing(true)}
          />
        )}
      </TabsContent>
      {isDirector && (
        <TabsContent value="audit">
          <PaymentMethodsAuditTab />
        </TabsContent>
      )}
      {reviewing && changes.length > 0 && (
        <SettingChangeDialog changes={changes} onClose={() => setReviewing(false)} onRefresh={onRefresh} onSaved={saved} />
      )}
    </Tabs>
  );
}

export function PaymentMethodsPage() {
  const { usuario } = useAuth();
  const query = useInstituteSettings();
  const isDirector = usuario?.roles?.includes('DIRECTOR') === true;

  return (
    <PageContainer title="Medios de pago" description="Qué medios usa el instituto para cobrar.">
      {query.isPending && <LoadingSettings />}
      {query.isError && <LoadErrorState error={query.error} onRetry={() => query.refetch()} resource="los medios de pago" />}
      {query.data && <SettingsContent settings={query.data} isDirector={isDirector} onRefresh={() => query.refetch()} />}
    </PageContainer>
  );
}
