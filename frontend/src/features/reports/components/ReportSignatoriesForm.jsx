import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { ReportSignatoryPicker } from '@/features/reports/components/ReportSignatoryPicker';
import { signatoryComparisonRows } from '@/features/reports/lib/reportSignatories';

export function ReportSignatoriesForm({ editor }) {
  const selectedFirst = editor.candidates.find((candidate) => candidate.id === editor.firstId) ?? null;
  const selectedSecond = editor.candidates.find((candidate) => candidate.id === editor.secondId) ?? null;
  const rows = signatoryComparisonRows({
    signers: editor.signers,
    firstId: editor.firstId,
    secondId: editor.secondId,
    candidates: editor.candidates,
  });

  return (
    <div className="flex flex-col gap-4">
      {editor.saveError && (
        <Notice tone="danger" role="alert">
          {editor.saveError}
        </Notice>
      )}
      <ReportSignatoryPicker
        label="Primer firmante"
        value={editor.firstId}
        options={editor.firstOptions}
        selected={selectedFirst}
        onChange={editor.chooseFirst}
      />
      <ReportSignatoryPicker
        label="Segundo firmante"
        value={editor.secondId}
        options={editor.secondOptions}
        selected={selectedSecond}
        excluded={selectedFirst}
        onChange={editor.chooseSecond}
      />
      <ChangesTable rows={rows} />
      <span className="text-size-13 text-ink-soft">¿Falta alguien? Autorizá «Reportes» en Firmantes.</span>
    </div>
  );
}
