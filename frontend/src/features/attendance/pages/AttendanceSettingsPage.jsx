import { PageContainer } from '@/components/PageContainer';
import { AbsenceTypesCard } from '@/features/attendance/components/AbsenceTypesCard';
import { ReinstatementLimitCard } from '@/features/attendance/components/ReinstatementLimitCard';

export function AttendanceSettingsPage() {
  return (
    <PageContainer title="Configuración de asistencia" description="Tipos de inasistencia y tope de reincorporaciones de toda la institución.">
      <AbsenceTypesCard />
      <ReinstatementLimitCard />
    </PageContainer>
  );
}
