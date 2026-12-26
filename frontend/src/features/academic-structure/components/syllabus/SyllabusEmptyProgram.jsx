import { useState } from 'react';
import { Card } from '@/components/Card';
import { ChoiceChip } from '@/components/ChoiceChip';
import { EmptyState } from '@/components/EmptyState';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Button } from '@/components/ui/button';
import { SyllabusSourcePicker } from './SyllabusSourcePicker';

const OWN_MODE = 'own';
const OTHER_MODE = 'other';

function copyFor(kind) {
  if (kind === 'course-subject') {
    return {
      title: 'Este módulo todavía no tiene programa',
      text: 'Cargá el temario del módulo o usá el de otro módulo que ya lo tenga. Mientras tanto se muestra solo por su nombre, como hasta ahora.',
      otherLabel: 'Usar el programa de otro módulo o versión',
    };
  }
  return {
    title: 'Esta materia todavía no tiene programa',
    text: 'Cargá el programa de la resolución o usá el de otra materia que ya lo tenga.',
    otherLabel: 'Usar el programa de otra materia o versión',
  };
}

const MODE_HINTS = {
  [OWN_MODE]: 'Lo editás solo desde acá. Podés pegar el texto de cada rubro tal como figura en la resolución.',
  [OTHER_MODE]: 'Es una referencia, no una copia. Si cambia allá, cambia acá.',
};

export function SyllabusEmptyProgram({ owner, canManage, onStartBlank }) {
  const [mode, setMode] = useState(OWN_MODE);
  const copy = copyFor(owner.kind);

  if (!canManage) {
    return (
      <Card className="flex flex-col gap-4 p-5">
        <EmptyState variant="initial" title="Todavía no tiene programa" description="Lo carga quien administra la estructura académica." />
        <ReadOnlyNotice>Tu rol puede ver el programa pero no cargarlo.</ReadOnlyNotice>
      </Card>
    );
  }

  return (
    <Card className="flex flex-col gap-5 p-5">
      <EmptyState variant="initial" title={copy.title} description={copy.text} />
      <div role="group" aria-label="Cómo cargar el programa" className="flex flex-wrap gap-2">
        <ChoiceChip selected={mode === OWN_MODE} onClick={() => setMode(OWN_MODE)}>
          Cargar un programa propio
        </ChoiceChip>
        <ChoiceChip selected={mode === OTHER_MODE} onClick={() => setMode(OTHER_MODE)}>
          {copy.otherLabel}
        </ChoiceChip>
      </div>
      <p className="text-size-13 text-ink-soft">{MODE_HINTS[mode]}</p>
      {mode === OWN_MODE ? (
        <div>
          <Button type="button" variant="primary" onClick={onStartBlank}>
            Empezar a cargar el programa
          </Button>
        </div>
      ) : (
        <SyllabusSourcePicker owner={owner} onCancel={() => setMode(OWN_MODE)} />
      )}
    </Card>
  );
}
