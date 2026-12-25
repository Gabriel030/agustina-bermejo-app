import { useState } from 'react';
import { Copy } from 'lucide-react';
import { Button } from '@/components/ui/button';

export function FeedbackReporterMail({ email }) {
  const [outcome, setOutcome] = useState('');

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(email);
      setOutcome('Mail copiado');
    } catch {
      setOutcome('No pudimos copiar el mail');
    }
  };

  return (
    <span className="flex flex-wrap items-center gap-x-2 gap-y-1">
      <span>{email}</span>
      <Button type="button" variant="outline" size="xs" className="pointer-coarse:min-h-11" onClick={copy}>
        <Copy aria-hidden="true" className="size-3.5" />
        Copiar mail
      </Button>
      <span role="status" className="text-size-12 text-ink-soft">{outcome}</span>
    </span>
  );
}
