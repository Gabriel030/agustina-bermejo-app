import { useState } from 'react';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group';
import { HeroSlider } from '@/components/HeroSlider';
import { cn } from '@/lib/utils';
import { NewsSlide } from '@/features/news/components/NewsCarousel';

const DEVICES = [
  { value: 'desktop', label: 'Escritorio' },
  { value: 'phone', label: 'Celular' },
];

export function NewsPreviewDialog({ item, open, onOpenChange }) {
  const [device, setDevice] = useState('desktop');
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>Así lo ve el alumnado</DialogTitle>
          <DialogDescription>Es el aspecto en el Inicio, en el tema que tenés elegido.</DialogDescription>
        </DialogHeader>
        <ToggleGroup
          type="single"
          variant="outline"
          spacing={0}
          value={device}
          onValueChange={(next) => next && setDevice(next)}
          aria-label="Dispositivo de la vista previa"
        >
          {DEVICES.map(({ value, label }) => (
            <ToggleGroupItem key={value} value={value} className="max-md:h-11">
              {label}
            </ToggleGroupItem>
          ))}
        </ToggleGroup>
        <div className="flex justify-center rounded-card border border-border bg-surface p-3">
          <div className={cn('w-full min-w-0', device === 'phone' && 'max-w-[340px]')} inert>
            <HeroSlider label="Vista previa de la novedad" slides={[{ key: 'preview', tone: 'accent', content: <NewsSlide item={item} /> }]} />
          </div>
        </div>
      </DialogContent>
    </Dialog>
  );
}
