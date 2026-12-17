import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { STATUS_MATRIX_REPORT_TYPE } from '@/features/reports/lib/statusMatrix';
import { saveErrorMessageOf, signatoryIdOf } from '@/features/reports/lib/reportSignatories';
import { useReplaceReportSignatories, useReportSignatories } from '@/features/reports/hooks/useReportSignatories';

export function useReportSignatoriesEditor({ onSaved }) {
  const signatories = useReportSignatories(STATUS_MATRIX_REPORT_TYPE);
  const replace = useReplaceReportSignatories(STATUS_MATRIX_REPORT_TYPE);
  const [choice, setChoice] = useState(null);

  const signers = signatories.data?.signers ?? [];
  const candidates = signatories.data?.candidates ?? [];
  const firstId = choice ? choice.first : (signers[0]?.id ?? null);
  const secondId = choice ? choice.second : (signers[1]?.id ?? null);

  function chooseFirst(value) {
    const next = signatoryIdOf(value);
    setChoice({ first: next, second: secondId === next ? null : secondId });
  }

  function chooseSecond(value) {
    setChoice({ first: firstId, second: signatoryIdOf(value) });
  }

  function save() {
    replace.mutate(
      { firstSignatoryId: firstId, secondSignatoryId: secondId },
      {
        onSuccess: () => {
          toast.success('Firmantes guardados para este reporte.');
          onSaved();
        },
      },
    );
  }

  function restoreDefaults() {
    replace.mutate(
      { firstSignatoryId: null, secondSignatoryId: null },
      {
        onSuccess: () => {
          toast.success('Este reporte vuelve a Representante legal y Director.');
          onSaved();
        },
      },
    );
  }

  return {
    signatories,
    signers,
    candidates,
    firstOptions: candidates.filter((candidate) => candidate.id !== secondId),
    secondOptions: candidates.filter((candidate) => candidate.id !== firstId),
    firstId,
    secondId,
    chooseFirst,
    chooseSecond,
    canSave: firstId != null && secondId != null && firstId !== secondId && !replace.isPending,
    save,
    restoreDefaults,
    saving: replace.isPending,
    saveError: replace.error ? saveErrorMessageOf(replace.error) : null,
  };
}
