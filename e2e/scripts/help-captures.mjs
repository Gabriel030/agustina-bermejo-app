import { execFileSync } from 'node:child_process';
import { mkdirSync, readdirSync, rmSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const e2eDir = fileURLToPath(new URL('..', import.meta.url));
const rawDir = join(e2eDir, 'test-results', 'help-captures');
const outDir = join(e2eDir, '..', 'frontend', 'public', 'ayuda', 'capturas');

rmSync(rawDir, { recursive: true, force: true });
execFileSync('npx', ['playwright', 'test', '-c', 'playwright.help-captures.config.js'], {
  cwd: e2eDir,
  stdio: 'inherit',
  env: { ...process.env, HELP_CAPTURES_DIR: rawDir },
});

mkdirSync(outDir, { recursive: true });
for (const file of readdirSync(rawDir).filter((name) => name.endsWith('.png'))) {
  execFileSync('convert', [join(rawDir, file), '-quality', '82', join(outDir, file.replace(/\.png$/, '.webp'))], { stdio: 'inherit' });
}
