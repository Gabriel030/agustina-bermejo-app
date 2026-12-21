import { CircleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { passkeyErrorMessage, passkeyErrorTone } from '@/features/identity/lib/passkeyErrors';

export function PasskeyErrorNotice({ error, className }) {
  if (!error) return null;
  const tone = passkeyErrorTone(error);
  return (
    <Notice tone={tone} icon={CircleAlert} role={tone === 'danger' ? 'alert' : 'status'} className={className}>
      {passkeyErrorMessage(error)}
    </Notice>
  );
}
