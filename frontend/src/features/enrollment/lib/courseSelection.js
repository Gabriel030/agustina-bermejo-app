const PARAMS = { tab: 'tipo', courseId: 'curso', editionId: 'comision', overrides: 'modulos' };

const parseOverrides = (value) =>
  Object.fromEntries(
    (value ?? '')
      .split(',')
      .filter(Boolean)
      .map((pair) => pair.split('-').map(Number)),
  );

const serialize = {
  tab: (tab) => (tab === 'course' ? 'curso' : null),
  courseId: (id) => (id == null ? null : String(id)),
  editionId: (id) => (id == null ? null : String(id)),
  overrides: (overrides) => Object.entries(overrides).map(([module, section]) => `${module}-${section}`).join(',') || null,
};

export function readCourseSelection(params) {
  return {
    tab: params.get(PARAMS.tab) === 'curso' ? 'course' : 'career',
    courseId: Number(params.get(PARAMS.courseId)) || null,
    editionId: Number(params.get(PARAMS.editionId)) || null,
    overrides: parseOverrides(params.get(PARAMS.overrides)),
  };
}

export function writeCourseSelection(params, changes) {
  const next = new URLSearchParams(params);
  Object.entries(changes).forEach(([key, value]) => {
    const text = serialize[key](value);
    if (text == null) next.delete(PARAMS[key]);
    else next.set(PARAMS[key], text);
  });
  return next;
}
