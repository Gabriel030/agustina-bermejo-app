import { Link } from 'react-router-dom';
import { InfoTip } from '@/components/InfoTip';
import { COURSE_WARNINGS } from '@/features/academic-structure/lib/courseListing';
import { editionCode } from '@/features/academic-structure/lib/courseEditions';

const ACTIONS = {
  MISSING_PRICE: 'Cargar precio',
  MISSING_PRECEPTOR: 'Asignar preceptor',
  FULL_WITH_WAITLIST: 'Ver comisión',
};

export function CourseWarningsTip({ courseName, warnings, detailPath }) {
  return (
    <InfoTip tone="warning" label={`${warnings.length} para decidir en ${courseName}`}>
      <p className="font-semibold text-ink">{warnings.length} para decidir</p>
      <ul className="mt-2 flex max-h-56 flex-col gap-2 overflow-y-auto">
        {warnings.map(({ kind, cycle }) => (
          <li key={`${kind}-${cycle?.id ?? 'course'}`}>
            <span className="block">
              {COURSE_WARNINGS[kind]}
              {cycle && ` · ${editionCode(cycle)}`}
            </span>
            <Link
              to={cycle ? `${detailPath}?comision=${cycle.id}` : detailPath}
              className="inline-block font-semibold text-primary underline-offset-2 hover:underline pointer-coarse:min-h-11"
            >
              {ACTIONS[kind]}
            </Link>
          </li>
        ))}
      </ul>
    </InfoTip>
  );
}
