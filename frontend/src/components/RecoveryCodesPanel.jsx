import { useState } from 'react';
import { Check, Copy, Download } from 'lucide-react';
import { Button } from '@/components/ui/button';

const FILE_NAME = 'codigos-de-recuperacion.txt';

export function RecoveryCodesPanel({ codes }) {
  const [copied, setCopied] = useState(false);
  const [copyFailed, setCopyFailed] = useState(false);

  async function copy() {
    try {
      await navigator.clipboard.writeText(codes.join('\n'));
      setCopied(true);
      setCopyFailed(false);
    } catch {
      setCopyFailed(true);
    }
  }

  function download() {
    const url = URL.createObjectURL(new Blob([`${codes.join('\n')}\n`], { type: 'text/plain' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = FILE_NAME;
    link.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="flex flex-col gap-3">
      <ul data-testid="recovery-codes" className="grid grid-cols-2 gap-2 rounded-control border border-border px-4 py-3 text-size-14 tabular-nums text-ink">
        {codes.map((code) => (
          <li key={code} className="select-all">
            {code}
          </li>
        ))}
      </ul>
      <div className="flex flex-wrap gap-2">
        <Button type="button" variant="outline" className="min-h-11" onClick={copy} aria-live="polite">
          {copied ? <Check aria-hidden="true" /> : <Copy aria-hidden="true" />}
          {copied ? 'Copiados' : 'Copiar'}
        </Button>
        <Button type="button" variant="outline" className="min-h-11" onClick={download}>
          <Download aria-hidden="true" />
          Descargar
        </Button>
      </div>
      {copyFailed && <p className="text-size-12 text-danger">No pudimos copiar. Seleccioná los códigos y copialos a mano.</p>}
    </div>
  );
}
