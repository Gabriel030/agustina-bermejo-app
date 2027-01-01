import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { courseEditionOptions } from '@/features/enrollment/lib/courseEdition';

export function CourseEditionSelect({ editions, value, onChange }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor="course-edition">Comisión</Label>
      <NativeSelect
        id="course-edition"
        value={value ?? ''}
        onChange={(event) => onChange(event.target.value ? Number(event.target.value) : null)}
      >
        <NativeSelectOption value="">Elegí una comisión</NativeSelectOption>
        {courseEditionOptions(editions).map((option) => (
          <NativeSelectOption key={option.id} value={option.id}>{option.label}</NativeSelectOption>
        ))}
      </NativeSelect>
    </div>
  );
}
