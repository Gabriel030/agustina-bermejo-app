import { TriangleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { missedRunMessage } from './monthlyRunLabels';

export function RunSupervisionBanner({ period, run, isCurrentPeriod }) {
  const message = isCurrentPeriod ? missedRunMessage(period, run) : null;
  if (!message) return null;
  return (
    <Notice role="alert" tone="warning" icon={TriangleAlert} title={message}>
      <span className="text-ink-soft">Simulá la emisión para revisar qué se va a generar y recuperala a mano.</span>
    </Notice>
  );
}
