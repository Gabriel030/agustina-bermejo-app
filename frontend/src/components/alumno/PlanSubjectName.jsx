import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';

export function PlanSubjectName({ path, name }) {
  if (!path) return name;
  return (
    <Link to={path} className="inline-flex min-h-11 items-center gap-1 text-primary hover:underline">
      {name}
      <ChevronRight className="size-4 shrink-0" aria-hidden="true" />
    </Link>
  );
}
