import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group';

const ITEM_CLASS = 'min-h-11 px-4 text-ink-soft data-[state=on]:bg-accent-soft data-[state=on]:text-primary md:min-h-8';

export function UsesCreditsField({ value, onChange }) {
  return (
    <div className="flex flex-col gap-1.5">
      <span className="text-size-13 font-bold text-ink">Créditos</span>
      <ToggleGroup
        type="single"
        variant="outline"
        spacing={0}
        value={value ? 'with' : 'without'}
        onValueChange={(next) => next && onChange(next === 'with')}
        aria-label="Créditos de la carrera"
      >
        <ToggleGroupItem value="with" className={ITEM_CLASS}>
          Con créditos
        </ToggleGroupItem>
        <ToggleGroupItem value="without" className={ITEM_CLASS}>
          Sin créditos
        </ToggleGroupItem>
      </ToggleGroup>
    </div>
  );
}
