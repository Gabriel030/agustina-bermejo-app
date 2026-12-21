import { isoToDisplay } from '@/lib/calendario';

export async function typeDate(user, input, iso) {
  await user.clear(input);
  await user.type(input, isoToDisplay(iso));
  await user.tab();
}
