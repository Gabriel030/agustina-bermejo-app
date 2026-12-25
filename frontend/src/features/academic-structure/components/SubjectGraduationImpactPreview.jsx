import { describeError } from '@/api/describeError';
import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';

const PREVIEW_LIMIT = 5;

function activationLabel(active) {
  return active ? 'Activado' : 'Desactivado';
}

function approvalLabel(approved) {
  return approved ? 'Aprobada' : 'Pendiente';
}

function eligibilityLabel(eligible) {
  return eligible ? 'Sí' : 'No';
}

function affectedSummary(count) {
  if (count === 0) return 'Ninguna matrícula cambia';
  return `${count} ${count === 1 ? 'matrícula cambia' : 'matrículas cambian'}`;
}

function graduationRows(impact) {
  return [
    {
      key: 'excludedFromGraduation',
      label: 'No cuenta para egresar',
      today: activationLabel(!impact.excludedFromGraduation),
      next: activationLabel(impact.excludedFromGraduation),
      difference: affectedSummary(impact.affectedCount),
    },
  ];
}

function AffectedStudentRow({ student }) {
  return (
    <li className="flex flex-col gap-1 border-t border-border pt-3 first:border-t-0 first:pt-0 sm:flex-row sm:items-center sm:justify-between sm:gap-4">
      <span className="font-medium text-ink">{student.studentName}</span>
      <span className="text-size-13 text-ink-soft">
        Materia: {approvalLabel(student.subjectApproved)} · Egresable: {eligibilityLabel(student.eligibleToCompleteNow)} →{' '}
        {eligibilityLabel(student.eligibleToCompleteAfter)}
      </span>
    </li>
  );
}

export function SubjectGraduationImpactPreview({ impact, isPending, error }) {
  if (isPending) return <Skeleton className="h-40 w-full" />;
  if (error) return <Notice tone="danger">{describeError(error).message}</Notice>;
  if (!impact) return null;

  const shownStudents = impact.affected.slice(0, PREVIEW_LIMIT);

  return (
    <section aria-labelledby="subject-graduation-impact-title" className="flex flex-col gap-5 rounded-card border border-border p-4">
      <Notice tone="warning" title="Los créditos requeridos del plan no se ajustan solos">
        Dirección debe ajustar el total de créditos de cada plan que usa esta materia.
      </Notice>
      <div className="flex flex-col gap-3">
        <h3 id="subject-graduation-impact-title" className="text-size-16 font-semibold text-ink">
          Cambios por aplicar
        </h3>
        <ChangesTable rows={graduationRows(impact)} />
      </div>
      <div className="flex flex-col gap-3">
        <div className="flex items-baseline justify-between gap-3">
          <h3 className="text-size-16 font-semibold text-ink">Matrículas que cambian de estado</h3>
          <span className="font-heading text-size-22 font-bold text-ink tabular-nums">{impact.affectedCount}</span>
        </div>
        {impact.affectedCount === 0 ? (
          <p className="text-size-13 text-ink-faint">Ninguna matrícula cambia de estado con esta opción.</p>
        ) : (
          <>
            <ul className="flex flex-col gap-3">
              {shownStudents.map((student) => (
                <AffectedStudentRow key={student.programEnrollmentId} student={student} />
              ))}
            </ul>
            {impact.affectedCount > shownStudents.length && (
              <p className="text-size-12 text-ink-faint">
                Mostrando {shownStudents.length} de {impact.affectedCount}. Rige solo para cálculos nuevos.
              </p>
            )}
          </>
        )}
      </div>
    </section>
  );
}
