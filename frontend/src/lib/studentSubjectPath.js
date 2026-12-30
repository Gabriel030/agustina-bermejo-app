const INTERACTIVE_SELECTOR = 'a, button, input, select, [role="button"]';

export function studentSubjectPath(enrollmentId) {
  return enrollmentId ? `/alumno/mis-carreras/materias/${enrollmentId}` : null;
}

export function subjectRowProps(path, navigate) {
  if (!path) return {};
  return {
    onClick: (event) => {
      if (event.target.closest(INTERACTIVE_SELECTOR)) return;
      navigate(path);
    },
  };
}
