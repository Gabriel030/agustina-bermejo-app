import { useNavigate, useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { TabCount } from '@/components/TabCount';
import { Button } from '@/components/ui/button';
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import { ContactListTab } from '@/features/billing/reminders/ContactListTab';
import { useContactList } from '@/features/billing/hooks/useCollectionReminders';
import { AccountStatementsView } from '@/features/billing/account-statements/AccountStatementsView';
import { ReceiptsTab } from '@/features/billing/account-statements/ReceiptsTab';
import { StudentAccount } from '@/features/billing/account-statements/StudentAccount';
import { useComprobantesAdmin } from '@/hooks/useBilling';
import { useRoleBasePath } from '@/features/academic-structure';

const TAB_ACCOUNT = 'estado-de-cuenta';
const TAB_RECEIPTS = 'comprobantes';
const TAB_CONTACT = 'para-contactar';

export function AdministrativoFacturacion() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const requestedTab = searchParams.get('tab');
  const studentId = searchParams.get('alumno');
  const tab = [TAB_RECEIPTS, TAB_CONTACT].includes(requestedTab) ? requestedTab : TAB_ACCOUNT;
  const { data: pendingReceipts } = useComprobantesAdmin();
  const pendingCount = pendingReceipts?.length ?? 0;
  const contactTotal = useContactList({ size: 1 }).data?.totalElements ?? 0;
  const accountBase = useRoleBasePath();

  function handleTabChange(value) {
    const next = new URLSearchParams();
    const student = searchParams.get('alumno');
    if (student) next.set('alumno', student);
    if (value !== TAB_ACCOUNT) next.set('tab', value);
    setSearchParams(next);
  }

  return (
    <PageContainer
      title="Estados de cuenta"
      description="Estado de cuenta de cada alumno, comprobantes emitidos y a quién hay que contactar."
      action={
        <Button variant="outline" onClick={() => navigate(`${accountBase}/corridas-de-facturacion`)}>
          Corridas
        </Button>
      }
    >
      <Tabs value={tab} onValueChange={handleTabChange}>
        <TabsList variant="line">
          <TabsTrigger value={TAB_ACCOUNT}>Estado de cuenta</TabsTrigger>
          <TabsTrigger value={TAB_RECEIPTS}>
            Comprobantes{' '}
            <TabCount count={pendingCount} />
          </TabsTrigger>
          <TabsTrigger value={TAB_CONTACT}>
            Para contactar{' '}
            <TabCount count={contactTotal} />
          </TabsTrigger>
        </TabsList>

        <TabsContent value={TAB_ACCOUNT} className="mt-5">
          {studentId ? <StudentAccount studentId={studentId} /> : <AccountStatementsView />}
        </TabsContent>

        <TabsContent value={TAB_RECEIPTS} className="mt-5">
          <ReceiptsTab />
        </TabsContent>

        <TabsContent value={TAB_CONTACT} className="mt-5">
          <ContactListTab accountBase={accountBase} />
        </TabsContent>
      </Tabs>
    </PageContainer>
  );
}
