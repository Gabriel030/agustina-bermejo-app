import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useOpenProgramCohorts, useProgramas } from '@/hooks/useCatalogo';
import { useStartApplication } from '@/features/crm/hooks/useProspectCrm';

const SELECT_CLASS = 'max-md:[&_select]:h-11';

export function ApplicationDialog({ prospectId, prospectName, open, onOpenChange }) {
  const [programId, setProgramId] = useState('');
  const [cohortId, setCohortId] = useState('');
  const [error, setError] = useState(null);
  const programs = useProgramas();
  const cohorts = useOpenProgramCohorts(programId ? Number(programId) : null);
  const start = useStartApplication(prospectId);

  function handleOpenChange(next) {
    if (!next) {
      setProgramId('');
      setCohortId('');
      setError(null);
    }
    onOpenChange(next);
  }

  function changeProgram(value) {
    setProgramId(value);
    setCohortId('');
  }

  async function submit(event) {
    event.preventDefault();
    setError(null);
    try {
      const result = await start.mutateAsync({ programId: Number(programId), cohortId: Number(cohortId) });
      toast.success(
        result.alreadyExisted
          ? `Ya tenía una solicitud para ${result.programName}`
          : `Solicitud de ingreso iniciada: ${result.programName}`,
      );
      handleOpenChange(false);
    } catch (e) {
      setError(describeError(e).message);
    }
  }

  const cohortOptions = cohorts.data ?? [];
  const noOpenCohorts = Boolean(programId) && cohorts.isSuccess && cohortOptions.length === 0;

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent>
        <form onSubmit={submit} className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Iniciar solicitud de ingreso</DialogTitle>
            <DialogDescription>{prospectName}. La solicitud queda pendiente de aprobación.</DialogDescription>
          </DialogHeader>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="application-program">Carrera</Label>
            <NativeSelect id="application-program" className={SELECT_CLASS} value={programId} required onChange={(e) => changeProgram(e.target.value)}>
              <NativeSelectOption value="">Elegí una carrera</NativeSelectOption>
              {(programs.data ?? []).map((program) => (
                <NativeSelectOption key={program.id} value={program.id}>{program.name}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="application-cohort">Cohorte</Label>
            <NativeSelect id="application-cohort" className={SELECT_CLASS} value={cohortId} disabled={!programId} required onChange={(e) => setCohortId(e.target.value)}>
              <NativeSelectOption value="">Elegí una cohorte</NativeSelectOption>
              {cohortOptions.map((cohort) => (
                <NativeSelectOption key={cohort.id} value={cohort.id}>{cohort.label}</NativeSelectOption>
              ))}
            </NativeSelect>
            {noOpenCohorts && <p className="text-size-12 text-ink-soft">Esta carrera no tiene cohortes con admisión abierta.</p>}
          </div>
          {error && <FieldError className="text-size-13">{error}</FieldError>}
          <DialogFooter>
            <Button type="button" variant="outline" className="max-md:h-11" onClick={() => handleOpenChange(false)}>Cancelar</Button>
            <Button type="submit" className="max-md:h-11" disabled={start.isPending || !programId || !cohortId}>Iniciar solicitud</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
