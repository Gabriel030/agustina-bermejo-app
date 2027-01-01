import process from 'node:process';
import { existsSync } from 'node:fs';
import { resolve } from 'node:path';
import { describe, expect, it } from 'vitest';
import { rolePrefix } from '@/lib/appPaths';
import { effectiveMenuItems } from '@/test/effectiveMenuItems';
import { ROLE_CONFIG } from '@/routes/roleConfig';
import { loadHelpTasks } from '@/features/help/lib/helpContentSource';
import { HELP_SECTIONS } from '@/features/help/lib/helpTasks';

const VALID_ROLES = ['alumno', 'docente', 'preceptor', 'administrativo', 'subdirector', 'director', 'platform_admin'];
const VALID_STATUSES = ['borrador', 'publicado'];
const REQUIRED_HEADINGS = ['Para qué sirve', 'Quién puede', 'Pasos', 'Reglas', 'Qué pasa después', 'Errores comunes'];
const TEMPLATE_EXEMPT_SECTIONS = HELP_SECTIONS.filter((section) => section.underRedesign).map((section) => section.id);
const REVIEW_MAX_DAYS = 90;
const DAY_MS = 24 * 60 * 60 * 1000;

const screenKey = (role, entry) => (entry.to.includes('?') ? entry.to : entry.to.replace(`${rolePrefix(role)}/`, '')).replace(/^\//, '');
const normalizeScreen = (screen) => screen.replace(/^\//, '');

describe('help content', () => {
  it('coversEveryMenuScreenOfEveryRole', async () => {
    const tasks = await loadHelpTasks();
    const uncovered = [];

    Object.keys(ROLE_CONFIG).forEach((role) => {
      effectiveMenuItems(role).forEach((entry) => {
        const key = screenKey(role, entry);
        const covered = tasks.some(
          (task) => task.roles.includes(role) && task.screens.map(normalizeScreen).includes(key),
        );
        if (!covered) uncovered.push(`${role}: ${entry.label} (${key})`);
      });
    });

    expect(uncovered).toEqual([]);
  });

  it('keepsRedesignedSectionsWithoutTemplateButWithScreenExceptions', async () => {
    const tasks = await loadHelpTasks();
    const redesigned = tasks.filter((task) => TEMPLATE_EXEMPT_SECTIONS.includes(task.section));

    expect(redesigned.length).toBeGreaterThan(0);
    redesigned.forEach((task) => expect(task.screens.length).toBeGreaterThan(0));
  });

  it('followsTheFixedTemplateWithValidRolesAndStatus', async () => {
    const tasks = await loadHelpTasks();
    const knownSections = HELP_SECTIONS.map((section) => section.id);
    const problems = [];

    tasks.forEach((task) => {
      if (!knownSections.includes(task.section)) problems.push(`${task.id}: unknown section`);
      if (task.roles.length === 0) problems.push(`${task.id}: no roles`);
      task.roles.forEach((role) => {
        if (!VALID_ROLES.includes(role)) problems.push(`${task.id}: invalid role ${role}`);
      });
      if (!VALID_STATUSES.includes(task.status)) problems.push(`${task.id}: invalid status ${task.status}`);
      if (!task.lastReview || Number.isNaN(Date.parse(task.lastReview))) problems.push(`${task.id}: invalid last_review`);
      if (TEMPLATE_EXEMPT_SECTIONS.includes(task.section)) return;
      const headings = task.blocks.filter((block) => block.type === 'heading' && block.level === 2).map((block) => block.text);
      if (JSON.stringify(headings) !== JSON.stringify(REQUIRED_HEADINGS)) {
        problems.push(`${task.id}: headings ${JSON.stringify(headings)}`);
      }
    });

    expect(problems).toEqual([]);
  });

  it('keepsEveryReferencedCaptureInThePublicFolderWithAlternativeText', async () => {
    const tasks = await loadHelpTasks();
    const captures = tasks.flatMap((task) => task.blocks.filter((block) => block.type === 'image'));
    const missing = captures
      .map((block) => block.src)
      .filter((src) => !existsSync(resolve(process.cwd(), 'public', src.slice(1))));
    const withoutAlt = captures.filter((block) => block.alt.trim() === '').map((block) => block.src);

    expect(missing).toEqual([]);
    expect(withoutAlt).toEqual([]);
  });

  it('warnsWithoutFailingWhenATaskWasNotReviewedRecently', async () => {
    const tasks = await loadHelpTasks();
    const now = Date.now();
    const stale = tasks.filter((task) => now - Date.parse(task.lastReview) > REVIEW_MAX_DAYS * DAY_MS);

    if (stale.length > 0) {
      console.warn(`Help tasks not reviewed in ${REVIEW_MAX_DAYS} days: ${stale.map((task) => task.id).join(', ')}`);
    }
    expect(Array.isArray(stale)).toBe(true);
  });
});
