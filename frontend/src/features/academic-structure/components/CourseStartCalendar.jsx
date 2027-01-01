import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/InfoTip';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { NativeSelect } from '@/components/ui/native-select';
import { useCiclos, useCycleOccupancies } from '@/features/academic-structure/hooks/useCiclos';
import { editionCode, editionPhase } from '@/features/academic-structure/lib/courseEditions';
import { cycleSeats, cycleWarnings, waitlistedInFullSections } from '@/features/academic-structure/lib/courseListing';
import { buildStartMonths } from '@/features/academic-structure/lib/startCalendar';
import { TEACHING_MODE_LABELS } from '@/lib/teachingMode';

const STARTS_PER_MONTH = 2;

function StartWarning({ cycle, occupancy, path }) {
  const warnings = cycleWarnings(cycle, occupancy);
  if (!warnings.length) return null;
  const waitlisted = waitlistedInFullSections(occupancy);
  const missingPreceptor = warnings.includes('MISSING_PRECEPTOR');
  return (
    <InfoTip tone="warning" label={`Para decidir en ${cycle.courseName} ${editionCode(cycle)}`}>
      {missingPreceptor && <p>Sin preceptor: nadie sigue la asistencia.</p>}
      {waitlisted > 0 && <p>Completa, con {waitlisted} en lista de espera.</p>}
      <Link to={path} className="mt-2 inline-block font-semibold text-primary underline-offset-2 hover:underline pointer-coarse:min-h-11">
        {missingPreceptor ? 'Asignar preceptor' : 'Ver comisión'}
      </Link>
    </InfoTip>
  );
}

function StartRow({ cycle, occupancy, detailPath }) {
  const path = `${detailPath(cycle.courseId)}?comision=${cycle.id}`;
  const seats = cycleSeats(occupancy);
  const day = cycle.startDate.slice(8, 10);
  const month = cycle.startDate.slice(5, 7);
  return (
    <li className="flex items-center justify-between gap-2 border-t border-border py-2 first:border-t-0">
      <Link to={path} className="min-w-0 flex-1 text-size-13-5 text-ink hover:text-primary pointer-coarse:min-h-11">
        <span className="block">
          <span className="font-semibold tabular-nums">{`${day}/${month}`}</span>
          {` · ${cycle.courseName}`}
          {cycle.teachingMode && ` · ${TEACHING_MODE_LABELS[cycle.teachingMode]}`}
        </span>
        {seats.capacity > 0 && (
          <span className="block text-size-12 text-ink-faint">{`${seats.enrolled} de ${seats.capacity}`}</span>
        )}
      </Link>
      <StartWarning cycle={cycle} occupancy={occupancy} path={path} />
    </li>
  );
}

export function CourseStartCalendar({ detailPath }) {
  const cycles = useCiclos({});
  const [offset, setOffset] = useState(0);
  const [courseId, setCourseId] = useState('');
  const [expanded, setExpanded] = useState([]);

  const starting = (cycles.data ?? [])
    .filter((cycle) => cycle.courseId != null && cycle.startDate && ['APPROVED', 'CLOSED'].includes(cycle.status))
    .map((cycle) => ({ ...cycle, phase: editionPhase(cycle) }));
  const months = buildStartMonths({
    cycles: starting.filter((cycle) => !courseId || String(cycle.courseId) === courseId),
    offset,
  });
  const shown = months.map((month) => ({
    ...month,
    visible: expanded.includes(month.key) ? month.starts : month.starts.slice(0, STARTS_PER_MONTH),
  }));
  const occupancies = useCycleOccupancies(shown.flatMap((month) => month.visible.map((cycle) => cycle.id)));
  const courses = [...new Map(starting.map((cycle) => [cycle.courseId, cycle.courseName])).entries()].sort((a, b) =>
    a[1].localeCompare(b[1], 'es'),
  );

  if (cycles.isError) return <LoadErrorState onRetry={cycles.refetch} resource="el calendario de inicios" />;

  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center gap-2">
        <Button variant="outline" size="icon" className="pointer-coarse:size-11" aria-label="Meses anteriores" onClick={() => setOffset((value) => value - 3)}>
          <ChevronLeft />
        </Button>
        <p aria-live="polite" className="font-semibold text-ink">{`${months[0].label} a ${months[2].label}`}</p>
        <Button variant="outline" size="icon" className="pointer-coarse:size-11" aria-label="Meses siguientes" onClick={() => setOffset((value) => value + 3)}>
          <ChevronRight />
        </Button>
        <div className="w-56 max-sm:w-full">
          <NativeSelect aria-label="Curso" value={courseId} onChange={(event) => setCourseId(event.target.value)}>
            <option value="">Todos los cursos</option>
            {courses.map(([id, name]) => (
              <option key={id} value={id}>{name}</option>
            ))}
          </NativeSelect>
        </div>
      </div>
      {cycles.isLoading ? (
        <Skeleton className="h-40 w-full" />
      ) : (
        <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
          {shown.map((month) => (
            <Card key={month.key} className="p-4" role="region" aria-label={month.label}>
              <h3 className="font-heading text-size-15 font-semibold text-ink">{`${month.label} · ${month.starts.length}`}</h3>
              {month.starts.length === 0 ? (
                <p className="py-2 text-size-13 text-ink-faint">Sin inicios</p>
              ) : (
                <ul>
                  {month.visible.map((cycle) => (
                    <StartRow key={cycle.id} cycle={cycle} occupancy={occupancies.get(cycle.id)} detailPath={detailPath} />
                  ))}
                </ul>
              )}
              {month.starts.length > month.visible.length && (
                <Button variant="outline" size="sm" className="pointer-coarse:min-h-11" onClick={() => setExpanded((keys) => [...keys, month.key])}>
                  {`Ver ${month.starts.length - month.visible.length} más`}
                </Button>
              )}
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
