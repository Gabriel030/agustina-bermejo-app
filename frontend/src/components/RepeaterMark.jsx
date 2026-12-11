import { Recycle } from 'lucide-react';
import { PopoverMark } from '@/components/PopoverMark';
import { isRepeater } from '@/lib/repeater';

export function RepeaterMark({ attemptNumber, className }) {
  if (!isRepeater(attemptNumber)) return null;

  return (
    <PopoverMark slot="repeater-mark" label={`Recursa la materia, ${attemptNumber}.º intento. Ver detalle`} icon={Recycle} className={className}>
      <span>Recursa la materia</span>
      <span className="font-bold">{attemptNumber}.º intento</span>
    </PopoverMark>
  );
}
