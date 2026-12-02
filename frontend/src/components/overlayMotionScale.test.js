import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';

const OVERLAY_AND_NAV_FILES = [
  'ui/dialog.jsx',
  'ui/alert-dialog.jsx',
  'ui/sheet.jsx',
  'ui/popover.jsx',
  'ui/dropdown-menu.jsx',
  'MobileMenu.jsx',
  'MobileDrawerLevel.jsx',
  'Sidebar.jsx',
  'RoleSwitcher.jsx',
  'GlassCard.jsx',
  'TopNavMenu.jsx',
  'topNavGridStyles.js',
];

const read = (file) => readFileSync(join(import.meta.dirname, file), 'utf8');

describe('overlay and navigation motion scale', () => {
  it.each(OVERLAY_AND_NAV_FILES)('%s uses only scale tokens', (file) => {
    const source = read(file);
    expect(source).not.toMatch(/transition-all/);
    expect(source).not.toMatch(/cubic-bezier\(/);
    expect(source).not.toMatch(/duration-\[/);
    expect(source).not.toMatch(/ease-\[/);
    expect(source).not.toMatch(/duration-(100|150|200|300|500)\b/);
  });

  it.each(['ui/dialog.jsx', 'ui/alert-dialog.jsx', 'ui/sheet.jsx'])('%s enters at base and exits at fast', (file) => {
    const source = read(file);
    expect(source).toContain('duration-base');
    expect(source).toContain('data-closed:duration-fast');
    expect(source).toContain('data-closed:ease-exit');
  });

  it.each(['ui/popover.jsx', 'ui/dropdown-menu.jsx'])('%s opens at fast', (file) => {
    expect(read(file)).toContain('duration-fast');
  });

  it('sidebar indicator slides at slow without bounce', () => {
    const source = read('Sidebar.jsx');
    expect(source).toContain('transition-transform duration-slow ease-standard');
    expect(source).not.toMatch(/1\.56/);
  });

  it.each(['MobileMenu.jsx', 'MobileDrawerLevel.jsx', 'RoleSwitcher.jsx', 'PublicTopBar.jsx', 'TopNav.jsx'])(
    '%s focus ring uses the focus token',
    (file) => {
      const source = read(file);
      expect(source).not.toMatch(/ring-ring/);
      expect(source).toContain('outline-(--focus-ring)');
    },
  );
});
