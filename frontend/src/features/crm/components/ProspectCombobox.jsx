import { useState } from 'react';
import { Check, ChevronsUpDown } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Command, CommandEmpty, CommandGroup, CommandInput, CommandItem, CommandList } from '@/components/ui/command';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { useCrmProspects } from '@/features/crm/hooks/useProspectCrm';
import { fullName } from '@/features/crm/lib/prospectCrm';
import { cn } from '@/lib/utils';

const SUGGESTIONS = 8;

export function ProspectCombobox({ id, value, onChange }) {
  const [open, setOpen] = useState(false);
  const [search, setSearch] = useState('');
  const prospects = useCrmProspects({ q: search.trim() || undefined, size: SUGGESTIONS });
  const items = prospects.data?.items ?? [];

  function choose(prospect) {
    onChange({ id: prospect.id, name: fullName(prospect) });
    setOpen(false);
  }

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button id={id} type="button" variant="outline" role="combobox" aria-expanded={open} className="h-10 w-full min-w-0 justify-between gap-2 font-normal max-md:h-11">
          <span className={cn('truncate', !value && 'text-ink-faint')}>{value?.name ?? 'Buscá por nombre'}</span>
          <ChevronsUpDown className="opacity-60" />
        </Button>
      </PopoverTrigger>
      <PopoverContent align="start" className="w-[max(var(--radix-popover-trigger-width),16rem)] max-w-[calc(100vw-2rem)] gap-0 bg-dialog-bg p-0">
        <Command shouldFilter={false}>
          <CommandInput value={search} onValueChange={setSearch} placeholder="Buscá por nombre" aria-label="Buscar interesado" />
          <CommandList>
            <CommandEmpty>{prospects.isLoading ? 'Buscando…' : 'Ningún interesado coincide'}</CommandEmpty>
            <CommandGroup>
              {items.map((prospect) => (
                <CommandItem key={prospect.id} value={String(prospect.id)} onSelect={() => choose(prospect)} className="min-h-11 px-3">
                  <span className="min-w-0 flex-1 truncate">{fullName(prospect)}</span>
                  <Check className={cn('size-4 shrink-0', value?.id === prospect.id ? 'opacity-100' : 'opacity-0')} />
                </CommandItem>
              ))}
            </CommandGroup>
          </CommandList>
        </Command>
      </PopoverContent>
    </Popover>
  );
}
