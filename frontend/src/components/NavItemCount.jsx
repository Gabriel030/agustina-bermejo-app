import { TabCount } from '@/components/TabCount';

export function NavItemCount({ item }) {
  return <TabCount count={item.count} />;
}
