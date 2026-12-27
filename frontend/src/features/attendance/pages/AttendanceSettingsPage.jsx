import { PageContainer } from '@/components/PageContainer';
import { AbsenceTypesCard } from '@/features/attendance/components/AbsenceTypesCard';
import { RiskThresholdCard } from '@/features/attendance/components/RiskThresholdCard';
import { ReinstatementLimitCard } from '@/features/attendance/components/ReinstatementLimitCard';

export function AttendanceSettingsPage() {
  return (
    <PageContainer title="Configuración de asistencia" description="Tipos de inasistencia, tope de reincorporaciones y umbral de riesgo de toda la institución.">
      <AbsenceTypesCard />
      <ReinstatementLimitCard />
      <RiskThresholdCard />
    </PageContainer>
  );
}
