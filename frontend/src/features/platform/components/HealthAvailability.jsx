import { LastReportSection } from '@/features/platform/components/LastReportSection';
import { percentOrNoData } from '@/features/platform/lib/lastReportView';

export function HealthAvailability({ availability7d, availability30d }) {
  const items = [
    { label: 'Últimos 7 días', value: percentOrNoData(availability7d) },
    { label: 'Últimos 30 días', value: percentOrNoData(availability30d) },
  ];
  return <LastReportSection title="Disponibilidad" items={items} />;
}
