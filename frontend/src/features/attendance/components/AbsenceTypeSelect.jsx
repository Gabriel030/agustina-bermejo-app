import { toast } from '@/components/ui/toast-store';
import { NativeSelect } from '@/components/ui/native-select';
import { describeError } from '@/api/describeError';
import { useAbsenceTypes, useAssignAbsenceType } from '@/features/attendance/hooks/useAbsenceTypes';
import { assignableOptions, describeAssignmentEffect } from '@/features/attendance/lib/absenceTypes';
import { formatIsoDate } from '@/features/attendance/lib/absenceRows';

const NO_TYPE = '';

export function AbsenceTypeSelect({ sectionEnrollmentId, entry, studentName }) {
  const typesQuery = useAbsenceTypes();
  const assign = useAssignAbsenceType(sectionEnrollmentId);
  const types = typesQuery.data ?? [];
  const currentId = entry.absenceTypeId ?? null;
  const options = assignableOptions(types, currentId);
  const selectId = `absence-type-${entry.id}`;

  async function change(event) {
    const value = event.target.value;
    try {
      await assign.mutateAsync({ attendanceId: entry.id, absenceTypeId: value === NO_TYPE ? null : Number(value) });
      toast.success(`Tipo de la inasistencia del ${formatIsoDate(entry.classDate)} actualizado`);
    } catch (error) {
      toast.error(describeError(error, { fallback: 'No pudimos asignar el tipo. Probá de nuevo.' }).message);
    }
  }

  return (
    <div className="flex min-w-44 flex-col gap-1" onClick={(event) => event.stopPropagation()}>
      <NativeSelect
        id={selectId}
        aria-label={`Tipo de inasistencia del ${formatIsoDate(entry.classDate)} de ${studentName}`}
        aria-describedby={`${selectId}-effect`}
        value={currentId === null ? NO_TYPE : String(currentId)}
        disabled={typesQuery.isPending || assign.isPending}
        onChange={change}
      >
        <option value={NO_TYPE}>Sin tipo (cuenta completa)</option>
        {options.map((option) => (
          <option key={option.id} value={String(option.id)} disabled={option.disabled}>
            {option.label}
          </option>
        ))}
      </NativeSelect>
      <span id={`${selectId}-effect`} className="text-size-12 text-ink-faint">
        {describeAssignmentEffect(types, currentId)}
      </span>
    </div>
  );
}
