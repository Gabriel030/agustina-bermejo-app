import { ExternalLink } from 'lucide-react';
import { Checkbox } from '@/components/ui/checkbox';
import { LEGAL_DOCUMENT_LABEL, LEGAL_DOCUMENT_PATH } from '@/features/identity/lib/legalDocuments';

const LINK_CLASS = 'font-semibold text-primary underline underline-offset-2';

export function LegalLink({ type }) {
  return (
    <a href={LEGAL_DOCUMENT_PATH[type]} target="_blank" rel="noopener noreferrer" className={LINK_CLASS}>
      {LEGAL_DOCUMENT_LABEL[type]}
      <span className="sr-only"> (se abre en una pestaña nueva)</span>
      <ExternalLink aria-hidden="true" className="ml-0.5 inline size-3 align-[-1px]" />
    </a>
  );
}

const ALL_DOCUMENTS = ['TERMS', 'PRIVACY'];

function DocumentsText({ documents }) {
  const hasTerms = documents.includes('TERMS');
  const hasPrivacy = documents.includes('PRIVACY');
  if (hasTerms && hasPrivacy) {
    return (
      <>
        , los <LegalLink type="TERMS" /> y la <LegalLink type="PRIVACY" />
      </>
    );
  }
  if (hasTerms) {
    return (
      <>
        {' '}y los <LegalLink type="TERMS" />
      </>
    );
  }
  if (hasPrivacy) {
    return (
      <>
        {' '}y la <LegalLink type="PRIVACY" />
      </>
    );
  }
  return null;
}

export function InstitutionalNoticesCheckbox({ id, checked, onCheckedChange, disabled, termsVersion, documents = ALL_DOCUMENTS }) {
  return (
    <div className="rounded-control border border-border p-3">
      <div className="flex items-start gap-3">
        <Checkbox
          id={id}
          checked={checked}
          onCheckedChange={(value) => onCheckedChange(value === true)}
          disabled={disabled}
          className="mt-0.5"
        />
        <label htmlFor={id} className="text-size-13 font-semibold text-ink">
          Acepto recibir avisos institucionales (novedades, fechas y calendario)
          <DocumentsText documents={documents} />.
        </label>
      </div>
      {termsVersion && <p className="mt-1.5 pl-7 text-size-12 text-ink-soft">Versión {termsVersion}</p>}
    </div>
  );
}
