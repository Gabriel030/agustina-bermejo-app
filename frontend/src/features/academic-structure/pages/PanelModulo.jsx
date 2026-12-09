import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Sheet, SheetContent, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { useAddCourseSubject } from '@/features/academic-structure/hooks/useCourses';
import { NativeSelect } from '@/components/ui/native-select';

const RECURRENCE_OPTIONS = [
  { value: '', label: 'Sin especificar' },
  { value: 'PROMOTIONAL', label: 'Promocional' },
  { value: 'ANNUAL', label: 'Anual' },
];

export function PanelModulo({ open, onClose, courseId }) {
  const [name, setName] = useState('');
  const [weeklyWorkload, setWeeklyWorkload] = useState('');
  const [sortOrder, setSortOrder] = useState('');
  const [subjectRecurrence, setSubjectRecurrence] = useState('');
  const [qualificationType, setQualificationType] = useState('');
  const [error, setError] = useState(null);
  const addModule = useAddCourseSubject(courseId);

  function handleClose() {
    setName('');
    setWeeklyWorkload('');
    setSortOrder('');
    setSubjectRecurrence('');
    setQualificationType('');
    setError(null);
    onClose();
  }

  async function handleAgregar() {
    if (!name.trim()) {
      setError('El nombre del módulo es obligatorio.');
      return;
    }
    setError(null);
    try {
      await addModule.mutateAsync({
        name: name.trim(),
        ...(weeklyWorkload && { weeklyWorkload: parseInt(weeklyWorkload) }),
        ...(sortOrder && { sortOrder: parseInt(sortOrder) }),
        ...(subjectRecurrence && { subjectRecurrence }),
        ...(qualificationType.trim() && { qualificationType: qualificationType.trim() }),
      });
      toast.success('Módulo agregado');
      handleClose();
    } catch {
      setError('No se pudo agregar el módulo. Intentá de nuevo.');
    }
  }

  return (
    <Sheet open={open} onOpenChange={(v) => !v && handleClose()}>
      <SheetContent className="flex flex-col gap-4 overflow-y-auto">
        <SheetHeader>
          <SheetTitle>Agregar módulo</SheetTitle>
        </SheetHeader>

        <div className="flex flex-col gap-4">
          <div className="flex flex-col gap-1.5">
            <label className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">
              Nombre <span className="text-danger">*</span>
            </label>
            <Input
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Ej. Introducción al tema"
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div className="flex flex-col gap-1.5">
              <label className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">
                Hs. semanales
              </label>
              <Input
                type="number"
                min={1}
                value={weeklyWorkload}
                onChange={(e) => setWeeklyWorkload(e.target.value)}
                placeholder="Ej. 2"
              />
            </div>
            <div className="flex flex-col gap-1.5">
              <label className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">
                Orden
              </label>
              <Input
                type="number"
                min={1}
                value={sortOrder}
                onChange={(e) => setSortOrder(e.target.value)}
                placeholder="Ej. 1"
              />
            </div>
          </div>

          <div className="flex flex-col gap-1.5">
            <label className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">
              Recurrencia
            </label>
            <NativeSelect
              value={subjectRecurrence}
              onChange={(e) => setSubjectRecurrence(e.target.value)}
            >
              {RECURRENCE_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>
                  {o.label}
                </option>
              ))}
            </NativeSelect>
          </div>

          <div className="flex flex-col gap-1.5">
            <label className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">
              Tipo de calificación
            </label>
            <Input
              value={qualificationType}
              onChange={(e) => setQualificationType(e.target.value)}
              placeholder="Ej. Numérica"
            />
          </div>

          {error && <p className="text-size-13 text-danger">{error}</p>}

          <div className="flex justify-end gap-2">
            <Button variant="outline" size="sm" onClick={handleClose}>
              Cancelar
            </Button>
            <Button variant="primary" size="sm" loading={addModule.isPending} onClick={handleAgregar}>
              Agregar
            </Button>
          </div>
        </div>
      </SheetContent>
    </Sheet>
  );
}
