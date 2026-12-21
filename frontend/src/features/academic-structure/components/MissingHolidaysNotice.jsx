import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import { TriangleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useHolidays } from '@/features/academic-structure/hooks/useHolidays';
import { MANAGE_HOLIDAYS_PERMISSION, firstMissingYear, yearsToCheck } from '@/features/academic-structure/lib/missingHolidays';

export function MissingHolidaysNotice({ holidaysPath }) {
  const years = useMemo(() => yearsToCheck(), []);
  const current = useHolidays(years[0]);
  const next = useHolidays(years[1] ?? years[0]);
  const { permissionCodes } = useMyPermissions();
  const missingYear = firstMissingYear(years, [current, years.length > 1 ? next : null]);
  if (missingYear === null) return null;
  const canLoad = !!permissionCodes?.has(MANAGE_HOLIDAYS_PERMISSION);
  return (
    <Notice tone="warning" role="status" icon={TriangleAlert} className="flex-wrap items-center">
      <p className="min-w-60 flex-1 text-size-14 font-medium">
        <strong className="font-bold">Faltan feriados de {missingYear}.</strong>{' '}
        {canLoad ? 'Sin ellos el calendario y los períodos de ese año quedan incompletos.' : 'Pedile a quien administra el instituto que los cargue.'}
      </p>
      {canLoad && (
        <Button asChild variant="outline" className="border-warning-ink text-warning-ink">
          <Link to={`${holidaysPath}?anio=${missingYear}`}>Cargar feriados</Link>
        </Button>
      )}
    </Notice>
  );
}
