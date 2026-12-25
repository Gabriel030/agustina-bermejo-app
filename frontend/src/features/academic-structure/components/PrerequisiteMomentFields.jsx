import { NativeSelect } from '@/components/ui/native-select';
import { FormField } from '@/features/academic-structure/components/FormField';
import {
  MOMENT_REQUIREMENT_OPTIONS,
  PROMOTION_BELOW_COURSE_MESSAGE,
  REQUIREMENT_MOMENTS,
  promotionBelowCourse,
} from '@/features/academic-structure/lib/prerequisiteLabels';

export function PrerequisiteMomentFields({ idPrefix, values, disabled = false, onChange }) {
  const incoherent = promotionBelowCourse(values);
  return (
    <div className="flex flex-col gap-3">
      {REQUIREMENT_MOMENTS.map(({ field, label }) => {
        const id = `${idPrefix}-${field}`;
        const error = incoherent && field === 'promotionRequirementType' ? PROMOTION_BELOW_COURSE_MESSAGE : undefined;
        return (
          <FormField key={field} id={id} label={label} error={error}>
            <NativeSelect
              id={id}
              value={values[field]}
              disabled={disabled}
              aria-invalid={error ? 'true' : undefined}
              aria-describedby={error ? `${id}-error` : undefined}
              onChange={(event) => onChange(field, event.target.value)}
            >
              {MOMENT_REQUIREMENT_OPTIONS.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </NativeSelect>
          </FormField>
        );
      })}
    </div>
  );
}
