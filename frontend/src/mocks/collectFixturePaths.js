import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

export function collectFixturePaths(contract, sourceDirectory) {
  const paths = new Set();
  for (const file of readdirSync(sourceDirectory, { recursive: true })) {
    if (!/\.jsx?$/.test(file) || /\.test\./.test(file)) continue;
    const source = readFileSync(join(sourceDirectory, file), 'utf8');
    if (!source.includes('fixtures/fromContract')) continue;
    for (const [, literal] of source.matchAll(/'(\/[^'?]*)'/g)) {
      if (contract.paths[literal]) paths.add(literal);
    }
  }
  return paths;
}
