import { Checkbox } from '@/components/ui/checkbox';

const ERROR_ID = 'replacement-assignments-error';

export function ReplacementAssignmentsPicker({ groups, selectedKeys, error, onToggle }) {
  const populatedGroups = groups.filter((group) => group.items.length > 0);
  return (
    <fieldset aria-describedby={error ? ERROR_ID : undefined} className="flex flex-col gap-3">
      <legend className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">
        Comisiones y cohortes del titular
        <span aria-hidden="true" className="ml-1 text-danger">
          *
        </span>
      </legend>
      {populatedGroups.map((group) => (
        <div key={group.kind} className="flex flex-col gap-1">
          <p className="text-size-12 font-semibold text-ink-soft">{group.label}</p>
          {group.items.map((item) => {
            const inputId = `replacement-assignment-${item.key.replace(':', '-')}`;
            return (
              <label
                key={item.key}
                htmlFor={inputId}
                className="flex min-h-11 cursor-pointer items-center gap-3 rounded-control px-2 hover:bg-muted/50"
              >
                <Checkbox
                  id={inputId}
                  checked={selectedKeys.includes(item.key)}
                  onCheckedChange={() => onToggle(item.key)}
                  aria-invalid={error ? 'true' : undefined}
                />
                <span className="flex min-w-0 flex-col">
                  <span className="text-size-14 font-medium text-ink">{item.name}</span>
                  {item.context && <span className="text-size-12 text-ink-soft">{item.context}</span>}
                </span>
              </label>
            );
          })}
        </div>
      ))}
      {error && (
        <p id={ERROR_ID} role="alert" className="text-size-12-5 text-danger">
          {error}
        </p>
      )}
    </fieldset>
  );
}
