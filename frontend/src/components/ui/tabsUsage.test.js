import { readdirSync, readFileSync } from 'node:fs';
import { join, relative } from 'node:path';
import { describe, expect, it } from 'vitest';

const SRC_DIR = join(import.meta.dirname, '..', '..');
const SCREEN_FILE_PATTERN = /\.jsx$/;
const TEST_FILE_PATTERN = /\.test\.jsx?$/;
const TABS_LIST_TAG = /<TabsList\b(?:[^>]|=>)*>/g;
const TABS_TRIGGER_TAG = /<TabsTrigger\b(?:[^>]|=>)*>/g;

function screenFiles(directory) {
  return readdirSync(directory, { withFileTypes: true }).flatMap((entry) => {
    const path = join(directory, entry.name);
    if (entry.isDirectory()) return entry.name === 'node_modules' ? [] : screenFiles(path);
    return SCREEN_FILE_PATTERN.test(entry.name) && !TEST_FILE_PATTERN.test(entry.name) ? [path] : [];
  });
}

function offendingFiles(tagPattern, isOffending) {
  return screenFiles(SRC_DIR)
    .filter((path) => (readFileSync(path, 'utf8').match(tagPattern) ?? []).some(isOffending))
    .map((path) => relative(SRC_DIR, path).split('\\').join('/'));
}

describe('tabs usage', () => {
  it('everyTabsListUsesTheLineVariant', () => {
    expect(offendingFiles(TABS_LIST_TAG, (tag) => !tag.includes('variant="line"'))).toEqual([]);
  });

  it('noTabsTriggerStretchesToTheFullWidth', () => {
    expect(offendingFiles(TABS_TRIGGER_TAG, (tag) => /\bflex-1\b/.test(tag))).toEqual([]);
  });

  it('noScreenNestsASecondTabsList', () => {
    const nested = screenFiles(SRC_DIR)
      .filter((path) => (readFileSync(path, 'utf8').match(TABS_LIST_TAG) ?? []).length > 1)
      .map((path) => relative(SRC_DIR, path).split('\\').join('/'));
    expect(nested).toEqual([]);
  });
});
