import { StatusPill } from '@/components/StatusPill';
import { useMyModules } from '@/hooks/useMyModules';
import { PAYMENT_STANDING_CONFIG } from '@/features/billing';
import { useProgramEnrollmentStandings } from '@/features/identity/hooks/useProgramEnrollmentStandings';
import { useInscripcionesACarrera } from '@/features/identity/hooks/useMatriculaAlumno';

export function PaymentStandingPills({ studentId }) {
  const { billingMode } = useMyModules();
  const billingOn = billingMode === 'MIRROR' || billingMode === 'FULL';
  const enrollmentsQuery = useInscripcionesACarrera(studentId);
  const enrollments = (enrollmentsQuery.data ?? []).filter((enrollment) => enrollment.status === 'ENROLLED');
  const standings = useProgramEnrollmentStandings(enrollments, { enabled: billingOn });
  if (!billingOn) return null;
  const visible = enrollments
    .map((enrollment, index) => ({ enrollment, standing: standings[index]?.data }))
    .filter(({ standing }) => standing && PAYMENT_STANDING_CONFIG[standing.status]);
  if (!visible.length) return null;
  return (
    <>
      {visible.map(({ enrollment, standing }) => {
        const config = PAYMENT_STANDING_CONFIG[standing.status];
        return (
          <StatusPill key={enrollment.id} tone={config.tone} dot>
            {visible.length > 1 ? `${enrollment.programName}: ${config.label}` : config.label}
          </StatusPill>
        );
      })}
    </>
  );
}
