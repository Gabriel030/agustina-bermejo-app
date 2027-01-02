export function offerPaths(roleBase) {
  const isDirector = roleBase === 'director';
  return {
    programsList: isDirector ? '/oferta-academica?tab=carreras' : '/gestion-academica?section=carreras',
    coursesList: isDirector ? '/oferta-academica?tab=cursos' : '/gestion-academica?section=cursos',
    programDetail: (id) => (isDirector ? `/oferta-academica/carreras/${id}` : `/gestion-academica/carreras/${id}`),
    courseDetail: (id) => (isDirector ? `/oferta-academica/cursos/${id}` : `/gestion-academica/cursos/${id}`),
    programEdit: (id) => `/gestion-academica/carreras/${id}/editar`,
  };
}
