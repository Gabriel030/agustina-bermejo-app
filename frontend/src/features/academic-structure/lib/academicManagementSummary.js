export const MAX_RECENT_PROGRAMS = 3;

function pad(value) {
  return String(value).padStart(2, '0');
}

export function toIsoDate(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

function isOpenForAdmission(cohort, todayIso) {
  return Boolean(cohort.admissionEnd) && cohort.admissionEnd >= todayIso;
}

export function buildAcademicManagementSummary({ programs, courses, subjects, cohortsByProgramId, today }) {
  const todayIso = toIsoDate(today);
  const activePrograms = programs.filter((program) => program.status === 'ACTIVE');
  const openCohortsCount = activePrograms.reduce(
    (total, program) =>
      total + (cohortsByProgramId[program.id] ?? []).filter((cohort) => isOpenForAdmission(cohort, todayIso)).length,
    0,
  );
  const publishedWithoutOpenCohorts = activePrograms.filter(
    (program) =>
      program.visibleInCatalog &&
      !(cohortsByProgramId[program.id] ?? []).some((cohort) => isOpenForAdmission(cohort, todayIso)),
  );
  const recentPublishedPrograms = programs
    .filter((program) => program.visibleInCatalog)
    .sort((a, b) => b.id - a.id)
    .slice(0, MAX_RECENT_PROGRAMS);

  return {
    activeProgramsCount: activePrograms.length,
    publishedProgramsCount: activePrograms.filter((program) => program.visibleInCatalog).length,
    activeCoursesCount: courses.filter((course) => course.status === 'ACTIVE').length,
    subjectsCount: subjects.length,
    openCohortsCount,
    activePrograms,
    publishedWithoutOpenCohorts,
    recentPublishedPrograms,
  };
}
