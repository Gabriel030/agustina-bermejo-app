import { Users } from 'lucide-react';
import { FieldError } from '@/components/FieldError';
import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { useActiveRole } from '@/hooks/useActiveRole';
import { TemplateSignatoryField } from '@/features/graduation/certificates/components/TemplateSignatoryField';
import { selectedSignatoriesOf } from '@/features/graduation/certificates/lib/certificateTemplate';

export function TemplateSignatories({ documentName, form, readOnly, signatories, errors, showRequired, onChange }) {
  const { roleBase } = useActiveRole();
  if (signatories.isPending) return (
      <div role="status" aria-label="Cargando firmantes">
        <Skeleton className="h-24" />
      </div>
    );
  if (signatories.isError) {
    return (
      <div role="alert" className="flex flex-col items-start gap-2">
        <p className="text-size-14 text-ink-soft">No pudimos cargar los firmantes.</p>
        <Button type="button" variant="outline" size="sm" className="min-h-11 md:min-h-7" onClick={() => signatories.refetch()}>
          Reintentar
        </Button>
      </div>
    );
  }
  const list = signatories.data;
  if (list.length === 0) {
    return (
      <Card className="p-4">
        <EmptyState
          icon={Users}
          title="Nadie puede firmar este documento"
          description={
            readOnly
              ? `Pedile al Director que habilite a un firmante para «${documentName}».`
              : `Habilitá el permiso para «${documentName}» a un firmante, en Firmantes.`
          }
          action={
            readOnly ? null : (
              <Button asChild variant="outline" className="min-h-11 md:min-h-8">
                <Link to={`/${roleBase}/firmantes`}>Ir a Firmantes</Link>
              </Button>
            )
          }
        />
      </Card>
    );
  }
  const missingFirst = showRequired ? errors.signatory1Id : undefined;
  const unsigned = selectedSignatoriesOf(form, list).filter(({ signatory }) => signatory && !signatory.hasSignature);
  const selectedIds = [form.signatory1Id, form.signatory2Id].filter((id) => id != null);
  return (
    <div className="flex flex-col gap-3">
      <TemplateSignatoryField
        selectedIds={selectedIds}
        signatories={list}
        readOnly={readOnly}
        error={missingFirst ?? errors.signatory2Id}
        onChange={(ids) => onChange({ ...form, signatory1Id: ids[0] ?? null, signatory2Id: ids[1] ?? null })}
      />
      {unsigned.length > 0 ? (
        <FieldError className="text-size-12 font-medium">
          {unsigned.map(({ signatory }) => signatory.name).join(' y ')} {unsigned.length > 1 ? 'no tienen' : 'no tiene'} firma cargada. Cargala en Firmantes para poder publicar.
        </FieldError>
      ) : (
        <p className="text-size-12 text-ink-faint">Solo aparecen firmantes con permiso para este documento. Podés elegir hasta dos.</p>
      )}
    </div>
  );
}
