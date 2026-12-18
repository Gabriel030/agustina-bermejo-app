import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { Card } from '@/components/Card';
import { cn } from '@/lib/utils';

// Tarjeta de estadística (label chico en mayúscula + contenido grande) — antes
// reescrita a mano en Mis carreras (3 veces: 2 números, 1 barra de progreso).
// `children` es el contenido (número, número/total, barra) — deliberadamente
// libre en vez de props rígidas de "value/total", porque el contenido varía
// bastante entre usos (ver Mis carreras: "Avance del plan" es una barra, no
// un número).
export function StatCard({ label, children, className, icon: Icon, to }) {
  const card = (
    <Card className={cn('relative min-w-0 p-5', to && 'h-full transition-colors hover:bg-row-hover', className)}>
      <div className={cn('text-size-11 font-bold uppercase tracking-wide text-ink-faint', Icon && 'pr-6')}>{label}</div>
      {Icon && <Icon className="absolute top-4 right-4 size-4 text-ink-faint max-md:top-3 max-md:right-3" aria-hidden="true" />}
      <div className="mt-1 min-w-0 overflow-hidden tabular-nums">{children}</div>
      {to && <ChevronRight className="absolute right-3 bottom-3 size-4 text-ink-faint" aria-hidden="true" />}
    </Card>
  );
  if (!to) return card;
  return (
    <Link
      to={to}
      className="relative block min-w-0 rounded-card focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)"
    >
      {card}
    </Link>
  );
}
