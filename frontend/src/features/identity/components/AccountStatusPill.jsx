import { StatusPill } from '@/components/StatusPill';
import { ACCOUNT_STATUS } from '@/features/identity/lib/accountStatus';

export function AccountStatusPill({ status }) {
  const account = ACCOUNT_STATUS[status];
  if (!account) return null;
  return <StatusPill tone={account.tone}>{account.label}</StatusPill>;
}
