import { CircleX, ClipboardCheck, GraduationCap, TrendingUp, Wallet } from 'lucide-react';
import { StatCard } from '@/components/StatCard';
import { cn } from '@/lib/utils';
import { HomeTaskCard } from '@/features/workspace/components/HomeTaskCard';
import { ageText } from '@/features/workspace/lib/homeCards';

const ICONS = { inbox: ClipboardCheck, clip: ClipboardCheck, wallet: Wallet, alert: CircleX, receipt: TrendingUp, cap: GraduationCap };

const COUNT_TONE = { warning: 'text-warning-ink', danger: 'text-danger-ink' };

export function SummaryStatCard({ card, withAge = false }) {
  if (card.state !== 'ready') return <HomeTaskCard card={card} />;
  const age = withAge ? (card.foot ?? ageText(card.ageDays)) : null;
  const hint = [card.support, age].filter(Boolean).join(' · ');
  return (
    <StatCard label={card.title} icon={ICONS[card.icon]} to={card.to} hint={hint || undefined}>
      <span className={cn('font-heading text-size-greeting font-semibold leading-tight', card.count > 0 && COUNT_TONE[card.tone])}>{card.display ?? card.count}</span>
      {card.unit && <span className="sr-only"> {card.unit}</span>}
    </StatCard>
  );
}
