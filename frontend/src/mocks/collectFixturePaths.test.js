import { readdirSync, readFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import process from 'node:process';
import { describe, expect, it } from 'vitest';
import { collectFixturePaths } from '@/mocks/collectFixturePaths';

const SOURCE = resolve(process.cwd(), 'src');
const CONTRACT = JSON.parse(readFileSync(resolve(process.cwd(), '../contracts/openapi.json'), 'utf8'));

describe('collectFixturePaths', () => {
  it('finds every path that a fixture generates from the contract', () => {
    const requested = readdirSync(SOURCE, { recursive: true })
      .filter((file) => /\.jsx?$/.test(file) && !/\.test\./.test(file))
      .flatMap((file) => [...readFileSync(join(SOURCE, file), 'utf8').matchAll(/contract(?:List|Object)\(\s*'([^']+)'/g)].map((match) => match[1]));

    const collected = collectFixturePaths(CONTRACT, SOURCE);

    expect(requested.length).toBeGreaterThan(0);
    expect(requested.filter((path) => !collected.has(path))).toEqual([]);
  });
});
