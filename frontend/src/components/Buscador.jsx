import { Search } from 'lucide-react';
import { Input } from '@/components/ui/input';
import { cn } from '@/lib/utils';

export function SearchInput({ value, onChange, placeholder = 'Buscar…', ariaLabel, className, inputClassName, ...rest }) {
  return (
    <div className={cn('relative w-full min-w-0 md:w-1/3 md:min-w-56 md:max-w-xs', className)}>
      <Search aria-hidden="true" className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-ink-faint" />
      <Input
        {...rest}
        type="search"
        value={value}
        onChange={onChange}
        placeholder={placeholder}
        aria-label={ariaLabel}
        className={cn('bg-surface pl-9 max-md:h-11 dark:bg-surface', inputClassName)}
      />
    </div>
  );
}

export function Buscador({ value, onChange, placeholder, ariaLabel, className }) {
  return (
    <SearchInput
      value={value}
      onChange={(event) => onChange(event.target.value)}
      placeholder={placeholder}
      ariaLabel={ariaLabel}
      className={className}
    />
  );
}
