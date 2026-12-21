import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { FieldError } from '@/components/FieldError';
import { NativeSelect } from '@/components/ui/native-select';
import { describeError } from '@/api/describeError';
import { useAbsenceTypes, useAssignAbsenceType } from '@/features/attendance/hooks/useAbsenceTypes';
import { assignableOptions, describeAssignmentEffect } from '@/features/attendance/lib/absenceTypes';
import { formatIsoDate } from '@/features/attendance/lib/absenceRows';

const NO_TYPE = '';

export function AbsenceTypeSelect({ sectionEnrollmentId, entry, studentName }) {
  const typesQuery = useAbsenceTypes();
  const assign = useAssignAbsenceType(sectionEnrollmentId);
  const [errorMessage, setErrorMessage] = useState(null);
  const types = typesQuery.data ?? [];
  const currentId = entry.absenceTypeId ?? null;
  const options = assignableOptions(types, currentId);
  const currentIsInactive = currentId !== null && types.some((type) => type.id === currentId && !type.active);
  const selectId = `absence-type-${entry.id}`;

  async function change(event) {
    const value = event.target.value;
    setErrorMessage(null);
    try {
      await assign.mutateAsync({ attendanceId: entry.id, absenceTypeId: value === NO_TYPE ? null : Number(value) });
      toast.success(`Tipo de la inasistencia del ${formatIsoDate(entry.classDate)} actualizado`);
    } catch (error) {
      setErrorMessage(describeError(error, { fallback: 'No pudimos asignar el tipo. Probá de nuevo.' }).message);
    }
  }

  return (
    <div className="flex min-w-44 flex-col gap-1" onClick={(event) => event.stopPropagation()}>
      <NativeSelect
        id={selectId}
        aria-label={`Tipo de inasistencia del ${formatIsoDate(entry.classDate)} de ${studentName}`}
        aria-describedby={errorMessage ? `${selectId}-effect ${selectId}-error` : `${selectId}-effect`}
        aria-invalid={errorMessage ? 'true' : undefined}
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
      {currentIsInactive && (
        <span className="text-size-12 text-ink-faint">Este tipo se desactivó después de asignarse. Se conserva, pero ya no se puede elegir para otras inasistencias.</span>
      )}
      <FieldError id={`${selectId}-error`}>{errorMessage}</FieldError>
    </div>
  );
}
