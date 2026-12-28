import { GRADE_ROUNDING_MODE_LABEL } from '../lib/gradeRounding';

export function ClosureRoundingLine({ sheet }) {
  const mode = sheet.scheme?.courseworkRounding;
  if (!mode) return null;
  const closed = sheet.status === 'CLOSED';
  if (!closed && mode === 'NONE') return null;
  const label = GRADE_ROUNDING_MODE_LABEL[mode].toLowerCase();
  return (
    <p className="text-size-12 text-ink-faint">
      {closed ? (
        <>
          Calculado con redondeo de la cursada: <b className="font-semibold text-ink-soft">{label}</b>. Conserva ese valor aunque el redondeo cambie después.
        </>
      ) : (
        <>
          Redondeo de la cursada: <b className="font-semibold text-ink-soft">{label}</b>.
        </>
      )}
    </p>
  );
}
