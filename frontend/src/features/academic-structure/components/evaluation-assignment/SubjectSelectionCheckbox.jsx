import { Checkbox } from '@/components/ui/checkbox';

export function SubjectSelectionCheckbox({ label, checked, indeterminate = false, onToggle }) {
  return (
    <span className="inline-flex min-h-11 min-w-11 items-center justify-center" onClick={(event) => event.stopPropagation()}>
      <Checkbox
        checked={indeterminate ? 'indeterminate' : checked}
        onCheckedChange={onToggle}
        aria-label={label}
        className="size-6"
      />
    </span>
  );
}
