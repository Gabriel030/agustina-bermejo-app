import { describe, expect, it } from 'vitest';

const sources = import.meta.glob(['/src/**/*.js', '/src/**/*.jsx', '!/src/**/*.test.*', '!/src/test/**', '!/src/mocks/**'], {
  query: '?raw',
  import: 'default',
  eager: true,
});
const stylesheets = import.meta.glob('/src/**/*.css', { query: '?raw', import: 'default', eager: true });
const indexCss = stylesheets['/src/index.css'];
const appSource = sources['/src/App.jsx'];

const RULES = {
  noTransitionAll: { scope: 'js', pattern: /(?<![\w-])transition-all(?![\w-])/, exceptions: [
      '/src/features/announcements/components/EnvioYCaducidad.jsx',
      '/src/features/announcements/components/ParametrosDeSegmento.jsx',
      '/src/features/announcements/components/SeccionMensaje.jsx',
      '/src/features/notifications/components/NotificationBell.jsx',
    ],
    ceiling: 4 },
  noBareTransition: { scope: 'js', pattern: /(?<![\w-:])transition(?=[\s"'`])/, exceptions: [
      '/src/features/announcements/components/FilaAviso.jsx',
    ],
    ceiling: 1 },
  noLiteralDurationOrEase: { scope: 'js', pattern: /(?<![\w-])(duration|ease)-\[/, exceptions: [],
    ceiling: 0 },
  noLiteralCubicBezier: { scope: 'all', pattern: /cubic-bezier\(/, exceptions: [
      '/src/index.css',
    ],
    ceiling: 1 },
  noOvershootCurve: { scope: 'all', pattern: /cubic-bezier\([^)]*1\.56/, exceptions: [],
    ceiling: 0 },
  noNumericDurationClass: { scope: 'js', pattern: /(?<![\w-])duration-(75|100|150|200|300|500|700|1000)(?![\w-])/, exceptions: [
      '/src/features/notifications/components/NotificationBell.jsx',
    ],
    ceiling: 1 },
  noDeadDurationAlias: { scope: 'js', pattern: /(?<![\w-])duration-(fast|base|slow)(?![\w-])/, exceptions: [],
    ceiling: 0 },
  noTailwindDefaultEase: { scope: 'js', pattern: /(?<![\w-])ease-(in|out|in-out|linear)(?![\w-])/, exceptions: [],
    ceiling: 0 },
  noArbitraryAnimation: {
    scope: 'js',
    pattern: /(?<![\w-])animate-\[|(?<![\w-])infinite(?![\w-])|animation:\s*['"`]?[\w-]+\s+[\d.]+m?s/,
    exceptions: ['/src/features/workspace/pages/AlumnoInicio.jsx'],
    ceiling: 1,
  },
  noDecorativeLoopAnimation: { scope: 'js', pattern: /animate-(pulse|bounce|ping)/, exceptions: [
      '/src/features/billing/monthly-run/RunProgressCard.jsx',
      '/src/features/data-import/components/ImportProgressPanel.jsx',
    ],
    ceiling: 2 },
  noHoverTransformOrScale: {
    scope: 'js',
    pattern: /whileHover|whileTap|(?<![\w-])((group|peer)-)?(hover|active):-?(translate|scale)(?!-([xy]-)?0(?![\w.-]))/,
    exceptions: [
      '/src/components/GlassCard.jsx',
      '/src/features/identity/pages/ForgotPassword.jsx',
      '/src/features/identity/pages/Login.jsx',
      '/src/features/identity/pages/Registrarse.jsx',
      '/src/features/notifications/components/NotificationBell.jsx',
    ],
    ceiling: 5,
  },
  focusOutlineUsesFocusRingToken: {
    scope: 'js',
    pattern: /^(?!.*outline-\(--focus-ring\)).*focus-visible:outline-2/,
    exceptions: [
      '/src/features/announcements/components/EnvioYCaducidad.jsx',
      '/src/features/announcements/components/FilaAviso.jsx',
      '/src/features/announcements/components/ParametrosDeSegmento.jsx',
      '/src/features/announcements/components/SeccionMensaje.jsx',
      '/src/features/backups/components/BackupHowToRestore.jsx',
      '/src/features/enrollment/components/CourseSubjectPanel.jsx',
      '/src/features/enrollment/pages/AlumnoMisCursos.jsx',
      '/src/features/workspace/components/UpcomingEventsCard.jsx',
      '/src/features/workspace/components/calendar/CalendarAgendaRow.jsx',
      '/src/features/workspace/components/calendar/CalendarDayCell.jsx',
      '/src/features/workspace/components/calendar/CalendarEventButton.jsx',
      '/src/features/workspace/components/calendar/CalendarGrid.jsx',
    ],
    ceiling: 12,
  },
  noFocusRingUtilityOutsideUi: {
    scope: 'js',
    pattern: /(?<![\w-])((group|peer)-)?focus(-visible)?:(ring-([1-9]|\[)|ring-offset-)/,
    exceptions: [
      '/src/components/KpiFilterChip.jsx',
      '/src/components/charts/InfoTip.jsx',
      '/src/components/table/ColumnFilter.jsx',
      '/src/features/academic-structure/components/MonthGrid.jsx',
      '/src/features/billing/authorization/AuthorizationCells.jsx',
      '/src/features/billing/components/MonthPicker.jsx',
      '/src/features/billing/credit-notes/ReasonCards.jsx',
      '/src/features/billing/dashboard/FinancialDashboardPage.jsx',
      '/src/features/billing/dashboard/OfferCombobox.jsx',
      '/src/features/billing/discounts/DefinitionNameCell.jsx',
      '/src/features/billing/discounts/GrantedDiscountsTab.jsx',
      '/src/features/billing/discounts/LostBenefitsSection.jsx',
      '/src/features/billing/pricing/PricesPage.jsx',
      '/src/features/billing/reminders/SimulatedMailsPage.jsx',
      '/src/features/billing/runs/NightlyRunsTab.jsx',
      '/src/features/evaluation/components/GradeCorrectionSheet.jsx',
      '/src/features/evaluation/components/TabNotas.jsx',
      '/src/features/identity/components/NotificationMatrix.jsx',
      '/src/features/permissions/components/PermissionModeLegend.jsx',
      '/src/features/permissions/components/PermissionModuleSection.jsx',
      '/src/features/workspace/components/CurriculumMap.jsx',
      '/src/features/workspace/pages/StaffSectionRoster.jsx',
    ],
    ceiling: 22,
    skip: (path) => path.startsWith('/src/components/ui/'),
  },
};

const TOKENS_CSS = '/src/theme/tokens.css';

function filesFor(scope) {
  const entries = Object.entries(sources);
  if (scope === 'js') return entries;
  return [...entries, ...Object.entries(stylesheets).filter(([path]) => path !== TOKENS_CSS)];
}

function offendingFiles(rule) {
  return filesFor(rule.scope)
    .filter(([path]) => !(rule.skip?.(path) ?? false))
    .filter(([, text]) => text.split('\n').some((line) => rule.pattern.test(line)))
    .map(([path]) => path)
    .sort();
}

describe('motion and focus guards', () => {
  describe.each(Object.entries(RULES))('%s', (name, rule) => {
    it('noFileOutsideTheExceptionListBreaksTheRule', () => {
      const offenders = offendingFiles(rule).filter((path) => !rule.exceptions.includes(path));
      expect(offenders).toEqual([]);
    });

    it('everyListedExceptionStillBreaksTheRule', () => {
      const offenders = offendingFiles(rule);
      const stale = rule.exceptions.filter((path) => !offenders.includes(path));
      expect(stale).toEqual([]);
    });
  });

  it.each(Object.entries(RULES))('%s exceptionsNeverExceedTheirCeiling', (name, rule) => {
    expect(rule.exceptions.length).toBeLessThanOrEqual(rule.ceiling);
  });

  it('theRulesFlagTheirTargetPatterns', () => {
    expect(RULES.noTransitionAll.pattern.test('transition-all duration-300')).toBe(true);
    expect(RULES.noTransitionAll.pattern.test('transition-colors')).toBe(false);
    expect(RULES.noBareTransition.pattern.test('rounded transition hover:bg-x')).toBe(true);
    expect(RULES.noBareTransition.pattern.test('transition-colors duration-(--dur-fast)')).toBe(false);
    expect(RULES.noLiteralDurationOrEase.pattern.test('ease-[cubic-bezier(0.2,0,0,1)]')).toBe(true);
    expect(RULES.noNumericDurationClass.pattern.test('duration-300')).toBe(true);
    expect(RULES.noNumericDurationClass.pattern.test('duration-(--dur-base)')).toBe(false);
    expect(RULES.noDeadDurationAlias.pattern.test('duration-fast')).toBe(true);
    expect(RULES.noDeadDurationAlias.pattern.test('duration-(--dur-fast)')).toBe(false);
    expect(RULES.noTailwindDefaultEase.pattern.test('ease-in-out')).toBe(true);
    expect(RULES.noTailwindDefaultEase.pattern.test('ease-(--ease-out) ease-standard ease-exit')).toBe(false);
    expect(RULES.noHoverTransformOrScale.pattern.test('<m.div whileHover={{ y: -2 }}>')).toBe(true);
    expect(RULES.noHoverTransformOrScale.pattern.test('hover:scale-105')).toBe(true);
    expect(RULES.noHoverTransformOrScale.pattern.test('hover:bg-accent-soft')).toBe(false);
    expect(RULES.noHoverTransformOrScale.pattern.test('active:translate-y-0')).toBe(false);
    expect(RULES.noHoverTransformOrScale.pattern.test('aria-disabled:hover:translate-y-0')).toBe(false);
    expect(RULES.focusOutlineUsesFocusRingToken.pattern.test('focus-visible:outline-2 focus-visible:outline-brand')).toBe(true);
    expect(RULES.focusOutlineUsesFocusRingToken.pattern.test('focus-visible:outline-2 focus-visible:outline-(--focus-ring)')).toBe(false);
    expect(RULES.noFocusRingUtilityOutsideUi.pattern.test('focus-visible:ring-2')).toBe(true);
    expect(RULES.noFocusRingUtilityOutsideUi.pattern.test('focus-visible:ring-0')).toBe(false);
    expect(RULES.noFocusRingUtilityOutsideUi.pattern.test('group-focus-visible:ring-[3px]')).toBe(true);
    expect(RULES.noFocusRingUtilityOutsideUi.pattern.test('focus-visible:ring-offset-2')).toBe(true);
    expect(RULES.noHoverTransformOrScale.pattern.test('group-hover:translate-x-1')).toBe(true);
    expect(RULES.noArbitraryAnimation.pattern.test('animate-[pulse-ring_1.8s_ease-in-out_infinite]')).toBe(true);
    expect(RULES.noArbitraryAnimation.pattern.test("animation: 'tab-in 0.28s ease'")).toBe(true);
    expect(RULES.noArbitraryAnimation.pattern.test('animate-spin')).toBe(false);
    expect(RULES.noOvershootCurve.pattern.test('cubic-bezier(0.34,1.56,0.64,1)')).toBe(true);
    expect(RULES.noOvershootCurve.pattern.test('size-1.56')).toBe(false);
  });

  it('appKeepsMotionConfigReducedMotionUser', () => {
    expect(appSource).toMatch(/<MotionConfig reducedMotion="user">/);
    expect(indexCss).toMatch(/prefers-reduced-motion:\s*reduce/);
  });

  it('everyDurationAndEaseInTokensCssComesFromTheScale', () => {
    const tokens = stylesheets[TOKENS_CSS];
    expect(tokens).toMatch(/--dur-fast:\s*120ms/);
    expect(tokens).toMatch(/--dur-base:\s*200ms/);
    expect(tokens).toMatch(/--dur-slow:\s*300ms/);
    expect(indexCss).toMatch(/--ease-standard:\s*var\(--ease-out\)/);
  });
});
