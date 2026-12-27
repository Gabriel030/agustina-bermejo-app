const DIRECTOR_BASE = '/director';

export function offerPaths(basePath) {
  const isDirector = basePath === DIRECTOR_BASE;
  return {
    programsList: isDirector ? '/director/oferta-academica?tab=carreras' : '/administrativo/gestion-academica?section=carreras',
    coursesList: isDirector ? '/director/oferta-academica?tab=cursos' : '/administrativo/gestion-academica?section=cursos',
    programDetail: (id) => (isDirector ? `/director/oferta-academica/carreras/${id}` : `/administrativo/gestion-academica/carreras/${id}`),
    courseDetail: (id) => (isDirector ? `/director/oferta-academica/cursos/${id}` : `/administrativo/gestion-academica/cursos/${id}`),
    programEdit: (id) => `${isDirector ? DIRECTOR_BASE : '/administrativo'}/gestion-academica/carreras/${id}/editar`,
    courseEdit: (id) => `${isDirector ? DIRECTOR_BASE : '/administrativo'}/gestion-academica/cursos/${id}/editar`,
  };
}

const EDITOR_BASES = ['/director', '/administrativo'];

export function canEditOffer(permissionCodes, basePath, permissionCode) {
  const hasPermission = permissionCodes?.has(permissionCode) ?? false;
  return hasPermission && EDITOR_BASES.includes(basePath);
}
