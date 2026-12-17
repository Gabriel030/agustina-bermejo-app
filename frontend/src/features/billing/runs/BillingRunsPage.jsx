import { PageContainer } from '@/components/PageContainer';
import { NightlyRunsTab } from './NightlyRunsTab';

export function BillingRunsPage() {
  return (
    <PageContainer title="Corridas de facturación" description="Qué hizo el sistema cada noche">
      <NightlyRunsTab />
    </PageContainer>
  );
}
