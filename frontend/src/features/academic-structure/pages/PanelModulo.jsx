import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Sheet, SheetContent, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { useAddCourseSubject } from '@/features/academic-structure/hooks/useCourses';
import { NativeSelect } from '@/components/ui/native-select';
import { FormField } from '@/features/academic-structure/components/FormField';
import { GradePublicationCircuitField } from '@/features/academic-structure/components/GradePublicationCircuitField';
import { useCanChangeGradeCircuit } from '@/features/academic-structure/hooks/useCanChangeGradeCircuit';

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
  const [savedModule, setSavedModule] = useState(null);
  const canChangeGradeCircuit = useCanChangeGradeCircuit();
  const addModule = useAddCourseSubject(courseId);

  function handleClose() {
    setName('');
    setWeeklyWorkload('');
    setSortOrder('');
    setSubjectRecurrence('');
    setQualificationType('');
    setError(null);
    setSavedModule(null);
    onClose();
  }

  async function handleAgregar() {
    if (!name.trim()) {
      setError('El nombre del módulo es obligatorio.');
      return;
    }
    setError(null);
    try {
      const created = await addModule.mutateAsync({
        name: name.trim(),
        ...(weeklyWorkload && { weeklyWorkload: parseInt(weeklyWorkload) }),
        ...(sortOrder && { sortOrder: parseInt(sortOrder) }),
        ...(subjectRecurrence && { subjectRecurrence }),
        ...(qualificationType.trim() && { qualificationType: qualificationType.trim() }),
      });
      toast.success('Módulo agregado');
      if (canChangeGradeCircuit) {
        setSavedModule(created);
        return;
      }
      handleClose();
    } catch {
      setError('No se pudo agregar el módulo. Intentá de nuevo.');
    }
  }

  return (
    <Sheet open={open} onOpenChange={(v) => !v && handleClose()}>
      <SheetContent className="flex flex-col gap-4 overflow-y-auto">
        <SheetHeader>
          <SheetTitle>{savedModule ? savedModule.name : 'Agregar módulo'}</SheetTitle>
        </SheetHeader>

        {savedModule ? (
          <div className="flex flex-col gap-4">
            <GradePublicationCircuitField
              kind="course-subjects"
              subjectId={savedModule.id}
              initial={savedModule.gradePublicationCircuit}
              idPrefix="module-circuit"
            />
            <div className="flex justify-end">
              <Button variant="primary" size="sm" onClick={handleClose}>
                Listo
              </Button>
            </div>
          </div>
        ) : (
        <div className="flex flex-col gap-4">
          <FormField id="module-name" label="Nombre">
            <Input
              id="module-name"
              aria-required="true"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Ej. Introducción al tema"
            />
          </FormField>

          <div className="grid grid-cols-2 gap-3">
            <FormField id="module-weekly-workload" label="Hs. semanales" optional>
              <Input
                id="module-weekly-workload"
                type="number"
                min={1}
                value={weeklyWorkload}
                onChange={(e) => setWeeklyWorkload(e.target.value)}
                placeholder="Ej. 2"
              />
            </FormField>
            <FormField id="module-sort-order" label="Orden" optional>
              <Input
                id="module-sort-order"
                type="number"
                min={1}
                value={sortOrder}
                onChange={(e) => setSortOrder(e.target.value)}
                placeholder="Ej. 1"
              />
            </FormField>
          </div>

          <FormField id="module-recurrence" label="Recurrencia" optional>
            <NativeSelect
              id="module-recurrence"
              value={subjectRecurrence}
              onChange={(e) => setSubjectRecurrence(e.target.value)}
            >
              {RECURRENCE_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>
                  {o.label}
                </option>
              ))}
            </NativeSelect>
          </FormField>

          <FormField id="module-qualification-type" label="Tipo de calificación" optional>
            <Input
              id="module-qualification-type"
              value={qualificationType}
              onChange={(e) => setQualificationType(e.target.value)}
              placeholder="Ej. Numérica"
            />
          </FormField>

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
        )}
      </SheetContent>
    </Sheet>
  );
}
