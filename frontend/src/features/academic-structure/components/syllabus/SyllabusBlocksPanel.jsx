import { useState } from 'react';
import { Card } from '@/components/Card';
import { Button } from '@/components/ui/button';
import { isSyllabusBlockEmpty, countPendingSecondaryBlocks } from '@/features/academic-structure/lib/syllabusBlocks';
import { SyllabusBlock } from './SyllabusBlock';
import { SyllabusBlockField } from './SyllabusBlockField';
import { SyllabusBlockValue } from './SyllabusBlockValue';

const SECONDARY_BLOCKS_TOTAL = 5;

function secondaryHint(values) {
  const pending = countPendingSecondaryBlocks(values);
  const status = pending === SECONDARY_BLOCKS_TOTAL ? 'ninguno cargado' : `${SECONDARY_BLOCKS_TOTAL - pending} de ${SECONDARY_BLOCKS_TOTAL} cargados`;
  return `Formación, carga horaria, prácticas, entorno y perfil docente · ${status}`;
}

function BlockCard({ block, values, isEditing, form, disabled, unitsState }) {
  return (
    <SyllabusBlock block={block} showEmptyTag={!isEditing && isSyllabusBlockEmpty(block, values)}>
      {isEditing ? (
        <SyllabusBlockField block={block} form={form} disabled={disabled} unitsState={unitsState} />
      ) : (
        <SyllabusBlockValue block={block} values={values} />
      )}
    </SyllabusBlock>
  );
}

function MoreFieldsToggle({ isOpen, values, onToggle }) {
  return (
    <Card as="section" aria-label="Más rubros" className="flex flex-col gap-2 p-4 md:p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-size-12 text-ink-faint">{secondaryHint(values)}</p>
        <Button type="button" variant="text" aria-expanded={isOpen} onClick={onToggle}>
          {isOpen ? 'Ocultar más rubros' : 'Más rubros'}
        </Button>
      </div>
    </Card>
  );
}

export function SyllabusBlocksPanel({ primaryBlocks, secondaryBlocks, isEditing, values, form, disabled, unitsState }) {
  const [isMoreOpen, setIsMoreOpen] = useState(false);
  const cardProps = { values, isEditing, form, disabled, unitsState };
  return (
    <div className="flex min-w-0 flex-col gap-4">
      {primaryBlocks.map((block) => (
        <BlockCard key={block.key} block={block} {...cardProps} />
      ))}
      {secondaryBlocks.length > 0 && (
        <>
          <MoreFieldsToggle isOpen={isMoreOpen} values={values} onToggle={() => setIsMoreOpen((open) => !open)} />
          {isMoreOpen && secondaryBlocks.map((block) => <BlockCard key={block.key} block={block} {...cardProps} />)}
        </>
      )}
    </div>
  );
}
