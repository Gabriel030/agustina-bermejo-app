const LIST_SEGMENT = 'reglas-de-aprobacion';

export function gradingRuleSetsPathOf(pathname) {
  const [, roleSegment] = pathname.split('/');
  return `/${roleSegment}/${LIST_SEGMENT}`;
}
