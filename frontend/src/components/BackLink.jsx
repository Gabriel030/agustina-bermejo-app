import { ArrowLeft } from 'lucide-react';
import { Link } from 'react-router-dom';

export function BackLink({ to, label }) {
  return (
    <nav aria-label="Ruta">
      <Link to={to} className="inline-flex min-h-11 w-fit items-center gap-1.5 text-size-13 font-semibold text-primary hover:underline">
        <ArrowLeft className="size-4" aria-hidden="true" />
        {label}
      </Link>
    </nav>
  );
}
