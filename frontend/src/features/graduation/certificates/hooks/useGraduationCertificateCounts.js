import { useEligibleGraduates } from '@/features/graduation/certificates/hooks/useStaffGraduationCertificates';
import { useIssuedGraduationCertificates } from '@/features/graduation/certificates/hooks/useIssuedGraduationCertificates';

export function useGraduationCertificateCounts() {
  const eligible = useEligibleGraduates({ query: '', page: 1, size: 1 });
  const issued = useIssuedGraduationCertificates({ query: '', page: 1, size: 1 });
  return {
    eligible: eligible.data?.totalElements,
    issued: issued.data?.totalElements,
  };
}
