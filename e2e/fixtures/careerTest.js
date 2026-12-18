import { test as base } from '@playwright/test';
import { deactivateCreatedPrograms } from './academic.js';

export const test = base.extend({
  createdProgramsCleanup: [
    async ({ request }, use) => {
      await use();
      await deactivateCreatedPrograms(request);
    },
    { auto: true },
  ],
});

export { expect } from '@playwright/test';
