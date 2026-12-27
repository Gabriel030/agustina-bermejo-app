import { useQuery } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export const ALUMNOS_PAGE_SIZE = 25;

export function useAlumnos({ status, onboardingStatus, search, cohort, withoutCohort = false, missingDocuments = false, career, sort, page = 0, size = ALUMNOS_PAGE_SIZE, enabled = true } = {}) {
  return useQuery({
    queryKey: ['alumnos', { status, onboardingStatus, search, cohort, withoutCohort, missingDocuments, career, sort, page, size }],
    queryFn: () => {
      const params = new URLSearchParams();
      if (status) params.set('status', status);
      if (onboardingStatus) params.set('onboardingStatus', onboardingStatus);
      if (search) params.set('search', search);
      if (cohort) params.set('cohort', cohort);
      if (withoutCohort) params.set('withoutCohort', 'true');
      if (missingDocuments) params.set('missingDocuments', 'true');
      if (career) params.set('career', career);
      if (sort) params.set('sort', sort);
      params.set('page', String(page));
      params.set('size', String(size));
      return apiFetch(`/students?${params.toString()}`);
    },
    staleTime: 30_000,
    placeholderData: (previous) => previous,
    enabled,
  });
}

export function useStudentCohortCodes(enabled = true) {
  return useQuery({
    queryKey: ['alumnos', 'cohort-codes'],
    queryFn: () => apiFetch('/students/cohort-codes'),
    staleTime: 5 * 60_000,
    enabled,
  });
}

export function useStudentCareerNames(enabled = true) {
  return useQuery({
    queryKey: ['alumnos', 'career-names'],
    queryFn: () => apiFetch('/students/career-names'),
    staleTime: 5 * 60_000,
    enabled,
  });
}
