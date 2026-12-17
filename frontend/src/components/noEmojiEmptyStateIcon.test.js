import { describe, expect, it } from 'vitest';
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

function sourceFiles(dir) {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) return sourceFiles(path);
    return /\.jsx$/.test(name) && !/\.test\./.test(name) ? [path] : [];
  });
}

describe('emptyStateIcons', () => {
  it('neverPassesAnEmojiOrTextAsIcon', () => {
    const offenders = sourceFiles(join(dirname(fileURLToPath(import.meta.url)), '..')).filter((file) =>
      /icon=("[^"]*[^ -~]|\{[^}]*['"`][^ -~'"`]+['"`])/.test(readFileSync(file, 'utf8')),
    );
    expect(offenders).toEqual([]);
  });
});
