import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';

export function usePrograma(id) {
  return useQuery({ queryKey: ['programa', id], queryFn: () => apiFetch(`/programs/${id}`), enabled: !!id });
}

export function useCurso(id) {
  return useQuery({ queryKey: ['curso', id], queryFn: () => apiFetch(`/courses/${id}`), enabled: !!id });
}

export function useProgramaPricing(id, { enabled = true } = {}) {
  return useQuery({ queryKey: ['programa', id, 'pricing'], queryFn: () => apiFetch(`/programs/${id}/pricing`), enabled: !!id && enabled });
}

export function useCursoPricing(id, { enabled = true } = {}) {
  return useQuery({ queryKey: ['curso', id, 'pricing'], queryFn: () => apiFetch(`/courses/${id}/pricing`), enabled: !!id && enabled });
}

export function useOpenProgramCohorts(id) {
  return useQuery({
    queryKey: ['programa', id, 'cohorts'],
    queryFn: () => apiFetch(`/programs/${id}/cohorts`),
    enabled: !!id,
    select: (cohorts) => cohorts.filter((cohort) => cohort.admissionOpen),
  });
}

export function useCourseAdmissionPreview(courseId, editionId, { enabled }) {
  return useQuery({
    queryKey: ['curso', courseId, 'admission-preview', editionId ?? null],
    queryFn: () => apiFetch(`/me/course-enrollment-preview?courseId=${courseId}${editionId ? `&academicOfferingCycleId=${editionId}` : ''}`),
    enabled: !!courseId && enabled,
    retry: false,
  });
}

export function useStudentCourseAdmissionPreview(studentId, courseId, editionId, { enabled }) {
  return useQuery({
    queryKey: ['curso', courseId, 'admission-preview', studentId, editionId ?? null],
    queryFn: () => apiFetch(`/students/${studentId}/course-enrollment-preview?courseId=${courseId}${editionId ? `&academicOfferingCycleId=${editionId}` : ''}`),
    enabled: !!studentId && !!courseId && enabled,
    retry: false,
  });
}

export function useProgramaPlanDeEstudio(id) {
  return useQuery({ queryKey: ['programa', id, 'subjects'], queryFn: () => apiFetch(`/programs/${id}/subjects?status=ACTIVE`), enabled: !!id });
}

export function useCursoTemario(id) {
  return useQuery({ queryKey: ['curso', id, 'subjects'], queryFn: () => apiFetch(`/courses/${id}/subjects?status=ACTIVE`), enabled: !!id });
}

export function useMisSolicitudesCarrera(enabled = true) {
  return useQuery({ queryKey: ['mis-solicitudes-carrera'], queryFn: () => apiFetch('/me/program-enrollment-applications'), enabled });
}

export function useMisSolicitudesCurso(enabled = true) {
  return useQuery({ queryKey: ['mis-solicitudes-curso'], queryFn: () => apiFetch('/me/course-enrollment-applications'), enabled });
}

const PARTES_DOCUMENTOS_CARRERA = {
  DNI_FRENTE: 'dniFront',
  DNI_DORSO: 'dniBack',
  ANALITICO_SECUNDARIO: 'academicTranscript',
};

export function useSolicitarCarrera() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ programId, cohortId, documentos }) => {
      const formData = new FormData();
      formData.append('programId', programId);
      formData.append('cohortId', cohortId);
      Object.entries(PARTES_DOCUMENTOS_CARRERA).forEach(([tipo, parte]) => formData.append(parte, documentos[tipo]));
      return apiFetch('/me/program-enrollment-applications/with-documents', { method: 'POST', body: formData });
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['mis-solicitudes-carrera'] }),
  });
}

export function useInscribirmeCurso() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ body, idempotencyKey }) =>
      apiFetch('/me/course-enrollments', { method: 'POST', body, headers: { 'Idempotency-Key': idempotencyKey } }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['mis-solicitudes-curso'] });
      queryClient.invalidateQueries({ queryKey: ['me', 'course-enrollments'] });
    },
  });
}

export function useActualizarPerfilPropio() {
  return useMutation({
    mutationFn: (datos) => apiFetch('/me', { method: 'PUT', body: JSON.stringify(datos) }),
  });
}

export function useAgregarDocumentoSolicitudCarrera() {
  return useMutation({
    mutationFn: ({ applicationId, type, file }) => {
      const formData = new FormData();
      formData.append('file', file);
      return apiFetch(`/me/program-enrollment-applications/${applicationId}/documents?type=${type}`, {
        method: 'POST',
        body: formData,
      });
    },
  });
}

export function useMyDocuments() {
  return useQuery({ queryKey: ['me-documents'], queryFn: () => apiFetch('/me/documents') });
}
