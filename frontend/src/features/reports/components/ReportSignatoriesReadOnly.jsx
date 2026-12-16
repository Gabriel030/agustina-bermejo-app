import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';

export function ReportSignatoriesReadOnly({ signers }) {
  return (
    <div className="flex flex-col gap-3">
      <ReadOnlyNotice>Los firmantes los elige el Director.</ReadOnlyNotice>
      <ul className="flex flex-col gap-2">
        {signers.map((signer) => (
          <li key={signer.id} className="flex items-center justify-between gap-3 rounded-control border border-border p-3">
            <span className="font-semibold text-ink">{signer.name}</span>
            <span className="text-size-13 text-ink-soft">{signer.role}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}
