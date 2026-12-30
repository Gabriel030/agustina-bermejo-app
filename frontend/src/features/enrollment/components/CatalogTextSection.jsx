import { Card } from '@/components/Card';

export function CatalogTextSection({ heading, text }) {
  if (!text?.trim()) return null;
  return (
    <>
      <h2 className="font-heading text-size-15 font-semibold text-ink-soft">{heading}</h2>
      <Card className="whitespace-pre-line break-words p-5 text-size-14 text-ink">{text}</Card>
    </>
  );
}
