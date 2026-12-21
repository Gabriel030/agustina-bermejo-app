export const CLASSROOM_STATUS_FILTERS = [
  { id: 'ACTIVE', label: 'Activas' },
  { id: 'INACTIVE', label: 'Inactivas' },
  { id: 'ALL', label: 'Todas' },
];

export function classroomCounts(classrooms) {
  const active = classrooms.filter((classroom) => classroom.status === 'ACTIVE').length;
  return { ACTIVE: active, INACTIVE: classrooms.length - active, ALL: classrooms.length };
}

export function filterClassrooms(classrooms, status) {
  if (status === 'ALL') return classrooms;
  return classrooms.filter((classroom) => classroom.status === status);
}

export function emptyClassroomForm(classroom) {
  return { name: classroom?.name ?? '', capacity: classroom ? String(classroom.capacity) : '' };
}

export function findInactiveHomonym(classrooms, name, ownId) {
  const needle = name.trim().toLowerCase();
  if (!needle) return null;
  return classrooms.find((classroom) => classroom.id !== ownId && classroom.status !== 'ACTIVE' && classroom.name.trim().toLowerCase() === needle) ?? null;
}

export function validateClassroomForm(form, { classrooms, classroom }) {
  const errors = {};
  const name = form.name.trim();
  if (!name) {
    errors.name = 'Ingresá el nombre del aula.';
  } else {
    const homonym = classrooms.find((other) => other.id !== classroom?.id && other.name.trim().toLowerCase() === name.toLowerCase());
    if (homonym) {
      errors.name = homonym.status === 'ACTIVE' ? 'Ya existe un aula con ese nombre.' : `Ya existe un aula inactiva «${homonym.name}». Reactivala en vez de crear otra.`;
    }
  }
  const capacity = Number(form.capacity);
  if (!Number.isInteger(capacity) || capacity < 1) {
    errors.capacity = 'Ingresá una capacidad de 1 o más plazas.';
  } else if (classroom?.minimumCapacity && capacity < classroom.minimumCapacity) {
    errors.capacity = `La capacidad no puede ser menor a la de las comisiones que usan el aula (mínimo ${classroom.minimumCapacity}).`;
  }
  return errors;
}

export function isClassroomFormDirty(form, classroom) {
  if (!classroom) return form.name.trim() !== '' || form.capacity !== '';
  return form.name.trim() !== classroom.name || Number(form.capacity) !== classroom.capacity;
}
