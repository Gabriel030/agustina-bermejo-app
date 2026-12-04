import { useState } from 'react';
import { useAuth } from '@/context/AuthContext';
import { useNextInformativeSession, useProgramCohorts } from '@/features/enrollment/hooks/useCatalogOffering';
import { buildHeroSlides } from '@/features/enrollment/lib/catalogHero';
import { todayIsoDate } from '@/features/enrollment/lib/catalogOffering';

export function useCatalogHero(items) {
  const { roles } = useAuth();
  const [now] = useState(() => new Date());
  const programs = items.filter((item) => item.kind === 'program');
  const cohortsByProgram = useProgramCohorts(programs);
  const { session, isLoading: sessionLoading } = useNextInformativeSession({ enabled: roles.includes('ALUMNO') });
  const isLoading = sessionLoading || Object.values(cohortsByProgram).some((entry) => entry.isLoading);
  const slides = isLoading
    ? []
    : buildHeroSlides({ programs, cohortsByProgram, session, now, todayIso: todayIsoDate(now) });
  return { slides, isLoading, hasSession: !sessionLoading && Boolean(session) };
}
