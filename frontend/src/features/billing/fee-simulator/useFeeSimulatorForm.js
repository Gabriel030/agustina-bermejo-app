import { useState } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';
import { useAlumnos, useInscripcionesACarrera, useInscripcionesACurso } from '@/features/identity';
import { currentMonth } from '@/features/billing/discounts/grantForm';
import { enrollmentKey, parseEnrollmentKey } from '@/features/billing/hooks/useStudentDiscounts';
import { useFeeSimulation } from './useFeeSimulation';

const SEARCH_DEBOUNCE_MS = 300;
const MIN_SEARCH_LENGTH = 2;

function studentDisplayName(student) {
  return `${student.apellido}, ${student.nombre}`;
}

function enrollmentOptionsOf(programs, courses) {
  const programOptions = (programs ?? []).map((program) => ({
    key: enrollmentKey({ kind: 'program', id: program.id }),
    label: `${program.programName ?? `Carrera ${program.programId}`} · carrera`,
  }));
  const courseOptions = (courses ?? []).map((course) => ({
    key: enrollmentKey({ kind: 'course', id: course.id }),
    label: `${course.courseName ?? `Curso ${course.courseId}`} · curso`,
  }));
  return [...programOptions, ...courseOptions];
}

export function useFeeSimulatorForm() {
  const { roleBase } = useActiveRole();
  const [query, setQuery] = useState('');
  const [student, setStudent] = useState(null);
  const [enrollmentKeyValue, setEnrollmentKeyValue] = useState('');
  const [period, setPeriod] = useState(() => currentMonth());
  const [stale, setStale] = useState(false);
  const [result, setResult] = useState(null);

  const debouncedQuery = useDebouncedValue(query.trim(), SEARCH_DEBOUNCE_MS);
  const searchTerm = student ? '' : debouncedQuery;
  const studentsQuery = useAlumnos({ search: searchTerm, enabled: searchTerm.length >= MIN_SEARCH_LENGTH });
  const programsQuery = useInscripcionesACarrera(student?.id);
  const coursesQuery = useInscripcionesACurso(student?.id);
  const simulation = useFeeSimulation();

  const enrollment = parseEnrollmentKey(enrollmentKeyValue);
  const enrollmentOptions = enrollmentOptionsOf(programsQuery.data, coursesQuery.data);
  const enrollmentsLoading = !!student && (programsQuery.isLoading || coursesQuery.isLoading);
  const enrollmentsError = programsQuery.error ?? coursesQuery.error;
  const enrollmentsEmpty = !!student && !enrollmentsLoading && !enrollmentsError && enrollmentOptions.length === 0;
  const canSimulate = !!student && !!enrollment && !!period && !simulation.isPending;
  let blockedReason = null;
  if (!student) blockedReason = 'Elegí un alumno para simular.';
  else if (!enrollment) blockedReason = 'Elegí la inscripción para simular.';
  else if (!period) blockedReason = 'Elegí el período para simular.';

  function markChanged() {
    setStale(true);
  }

  function changeQuery(value) {
    setQuery(value);
    setStudent(null);
    setEnrollmentKeyValue('');
    markChanged();
  }

  function chooseStudent(chosen) {
    setStudent(chosen);
    setQuery(studentDisplayName(chosen));
    setEnrollmentKeyValue('');
    markChanged();
  }

  function chooseEnrollment(key) {
    setEnrollmentKeyValue(key);
    markChanged();
  }

  function changePeriod(next) {
    setPeriod(next);
    markChanged();
  }

  function simulate() {
    if (!canSimulate) return;
    const chosenStudent = student;
    simulation.mutate(
      {
        enrollmentType: enrollment.kind === 'program' ? 'PROGRAM' : 'COURSE',
        enrollmentId: enrollment.id,
        period,
      },
      {
        onSuccess: () => {
          setStale(false);
          setResult({
            studentName: studentDisplayName(chosenStudent),
            invoicesPath: `/${roleBase}/facturacion?alumno=${chosenStudent.id}`,
          });
        },
      },
    );
  }

  function retryEnrollments() {
    programsQuery.refetch();
    coursesQuery.refetch();
  }

  return {
    query,
    changeQuery,
    student,
    chooseStudent,
    searchOpen: !student && query.trim().length >= MIN_SEARCH_LENGTH,
    searchLoading: studentsQuery.isFetching,
    students: studentsQuery.data?.items ?? [],
    enrollmentKey: enrollmentKeyValue,
    chooseEnrollment,
    enrollmentOptions,
    enrollmentsLoading,
    enrollmentsError,
    enrollmentsEmpty,
    retryEnrollments,
    period,
    changePeriod,
    canSimulate,
    blockedReason,
    simulate,
    simulation,
    stale,
    result,
  };
}
