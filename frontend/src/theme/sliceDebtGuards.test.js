import { describe, expect, it } from 'vitest';

const sources = import.meta.glob('/src/**/*.{js,jsx}', { query: '?raw', import: 'default', eager: true });
const debtFiles = import.meta.glob('./guardDebt/*.json', { import: 'default', eager: true });

const EXCLUDED_PATH =
  /^\/src\/(components|theme|test|mocks)\/|\/billing\/|\/(BankAccountDetails|FinancieroTab|BillingModePanel|GraduationDebtCard)\.jsx$|\.test\.jsx?$/;

const HAND_MADE_NOTICE_BACKGROUND = /(?<![\w-])(?:[a-z-]+:)*bg-(?:warning|success|danger|neutral|info)-bg(?![\w-])/;
const ROUNDED_BOX = /(?<![\w-])(?:[a-z-]+:)*rounded(?!-full)(?![\w])/;
const TAILWIND_TEXT_SCALE = /(?<![\w-])(?:[a-z-]+:)*text-(?:xs|sm|base|lg|xl|2xl|3xl|4xl|5xl)(?![\w-])/;
const SUB_FLOOR_TEXT_SIZE = /(?<![\w-])(?:[a-z-]+:)*text-size-(?:10|10-5|11|11-5)(?![\w-])/;
const DIRECT_UI_TABLE_IMPORT = /from\s+['"]@\/components\/ui\/table['"]/;

function anyLine(text, pattern) {
  return text.split('\n').some((line) => pattern.test(line));
}

function findOpeningTags(text, tagName) {
  const tags = [];
  const opener = new RegExp(`<${tagName}(?=[\\s/>])`, 'g');
  for (const match of text.matchAll(opener)) {
    let depth = 0;
    let quote = null;
    let index = match.index + match[0].length;
    for (; index < text.length; index += 1) {
      const char = text[index];
      if (quote) {
        if (char === quote && text[index - 1] !== '\\') quote = null;
      } else if (depth > 0 && (char === '"' || char === "'" || char === '`')) {
        quote = char;
      } else if (char === '{') depth += 1;
      else if (char === '}') depth -= 1;
      else if (char === '>' && depth === 0) break;
    }
    tags.push(text.slice(match.index, index + 1));
  }
  return tags;
}

const RULES = {
  noHandWrittenPageHeading: {
    ceiling: 9,
    detect: (text) => /<h1(?=[\s>])/.test(text),
  },
  noHandMadeNoticeBox: {
    ceiling: 20,
    detect: (text) => anyLine(text, new RegExp(`(?=.*${HAND_MADE_NOTICE_BACKGROUND.source})(?=.*${ROUNDED_BOX.source})`)),
  },
  noTailwindTextScale: {
    ceiling: 26,
    detect: (text) => anyLine(text, TAILWIND_TEXT_SCALE),
  },
  noSubFloorTextSize: {
    ceiling: 12,
    detect: (text) => anyLine(text, SUB_FLOOR_TEXT_SIZE),
  },
  dataTableNeedsEmptyState: {
    ceiling: 1,
    detect: (text) =>
      findOpeningTags(text, 'DataTable').some((tag) => !/\{\.\.\./.test(tag) && !/(?<![\w-])emptyState\s*=/.test(tag)),
  },
  noDataTableScrollOrTableLayout: {
    ceiling: 1,
    detect: (text) =>
      findOpeningTags(text, 'DataTable').some((tag) => /mobileLayout\s*=\s*(?:\{\s*)?['"`](?:scroll|table)['"`]/.test(tag)),
  },
  noDirectUiTableImport: {
    ceiling: 13,
    detect: (text) => DIRECT_UI_TABLE_IMPORT.test(text),
  },
};

function violatingFiles(rule, sourceMap) {
  return Object.entries(sourceMap)
    .filter(([path, text]) => !EXCLUDED_PATH.test(path) && rule.detect(text))
    .map(([path]) => path)
    .sort();
}

function auditDebt(ruleName, rule, sourceMap, debtBySlice) {
  const violators = violatingFiles(rule, sourceMap);
  const owners = new Map();
  const problems = [];
  for (const [slice, debt] of Object.entries(debtBySlice)) {
    for (const path of debt[ruleName] ?? []) {
      if (owners.has(path)) problems.push(`${path}: listado en ${owners.get(path)} y ${slice}`);
      owners.set(path, slice);
      if (!violators.includes(path)) problems.push(`${path}: ya no rompe ${ruleName}, quitarlo de ${slice}`);
    }
  }
  for (const path of violators) {
    if (!owners.has(path)) problems.push(`${path}: rompe ${ruleName} y ninguna rebanada lo declara`);
  }
  if (owners.size > rule.ceiling) problems.push(`${ruleName}: ${owners.size} archivos superan el techo ${rule.ceiling}`);
  return problems;
}

function loadDebtBySlice() {
  return Object.fromEntries(
    Object.entries(debtFiles).map(([path, debt]) => [path.replace(/^.*\/(\w+)\.json$/, '$1'), debt]),
  );
}

describe('slice debt guards', () => {
  describe.each(Object.entries(RULES))('%s', (ruleName, rule) => {
    it('everyViolatingFileIsDeclaredByExactlyOneSliceAndNoStaleEntryRemains', () => {
      expect(auditDebt(ruleName, rule, sources, loadDebtBySlice())).toEqual([]);
    });
  });

  it('everyDebtFileNamesAKnownRuleAndExistingSource', () => {
    for (const [slice, debt] of Object.entries(loadDebtBySlice())) {
      for (const [ruleName, paths] of Object.entries(debt)) {
        expect(Object.keys(RULES), `${slice}: ${ruleName}`).toContain(ruleName);
        for (const path of paths) expect(sources[path], `${slice}: ${path}`).toBeDefined();
      }
    }
  });

  describe('detectors', () => {
    it('flagsHandWrittenH1', () => {
      expect(RULES.noHandWrittenPageHeading.detect('<h1 className="x">Hola</h1>')).toBe(true);
      expect(RULES.noHandWrittenPageHeading.detect('<PageContainer title="Hola" />')).toBe(false);
      expect(RULES.noHandWrittenPageHeading.detect('<h2 className="x">Hola</h2>')).toBe(false);
    });

    it('flagsHandMadeNoticeBoxOnly', () => {
      expect(RULES.noHandMadeNoticeBox.detect('<div className="rounded-card bg-warning-bg px-3">')).toBe(true);
      expect(RULES.noHandMadeNoticeBox.detect('<div className="md:bg-danger-bg rounded">')).toBe(true);
      expect(RULES.noHandMadeNoticeBox.detect('<span className="rounded-full bg-success-bg px-2">')).toBe(false);
      expect(RULES.noHandMadeNoticeBox.detect('<Notice tone="warning">')).toBe(false);
      expect(RULES.noHandMadeNoticeBox.detect('<div className="rounded-card bg-surface">')).toBe(false);
    });

    it('flagsTailwindTextScaleButNotTokenSizes', () => {
      expect(RULES.noTailwindTextScale.detect('className="text-sm text-ink"')).toBe(true);
      expect(RULES.noTailwindTextScale.detect('className="md:text-2xl"')).toBe(true);
      expect(RULES.noTailwindTextScale.detect('className="text-size-13 text-ink-soft text-base-x"')).toBe(false);
    });

    it('flagsSubFloorTextSizes', () => {
      expect(RULES.noSubFloorTextSize.detect('className="text-size-10"')).toBe(true);
      expect(RULES.noSubFloorTextSize.detect('className="text-size-11-5"')).toBe(true);
      expect(RULES.noSubFloorTextSize.detect('className="sm:text-size-10-5"')).toBe(true);
      expect(RULES.noSubFloorTextSize.detect('className="text-size-12 text-size-13"')).toBe(false);
    });

    it('flagsDataTableWithoutEmptyState', () => {
      expect(RULES.dataTableNeedsEmptyState.detect('<DataTable columns={columns} data={rows} />')).toBe(true);
      expect(
        RULES.dataTableNeedsEmptyState.detect('<DataTable\n columns={columns}\n emptyState={<EmptyState title="x" />}\n/>'),
      ).toBe(false);
      expect(RULES.dataTableNeedsEmptyState.detect('<DataTable columns={a > b ? c : d} data={rows}>\n</DataTable>')).toBe(true);
      expect(RULES.dataTableNeedsEmptyState.detect('<DataTable {...tableProps} />')).toBe(false);
    });

    it('flagsDataTableScrollOrTableLayout', () => {
      expect(RULES.noDataTableScrollOrTableLayout.detect('<DataTable mobileLayout="scroll" />')).toBe(true);
      expect(RULES.noDataTableScrollOrTableLayout.detect("<DataTable mobileLayout={'table'} />")).toBe(true);
      expect(RULES.noDataTableScrollOrTableLayout.detect('<DataTable mobileLayout="cards" />')).toBe(false);
      expect(RULES.noDataTableScrollOrTableLayout.detect('<DataTable columns={x} />')).toBe(false);
    });

    it('flagsDirectUiTableImport', () => {
      expect(RULES.noDirectUiTableImport.detect("import { Table } from '@/components/ui/table';")).toBe(true);
      expect(RULES.noDirectUiTableImport.detect("import { DataTable } from '@/components/table/DataTable';")).toBe(false);
    });

    it('excludesBillingTestsAndSharedComponents', () => {
      expect(EXCLUDED_PATH.test('/src/features/billing/pages/Facturas.jsx')).toBe(true);
      expect(EXCLUDED_PATH.test('/src/features/enrollment/pages/Foo.test.jsx')).toBe(true);
      expect(EXCLUDED_PATH.test('/src/components/Notice.jsx')).toBe(true);
      expect(EXCLUDED_PATH.test('/src/features/enrollment/pages/Foo.jsx')).toBe(false);
    });
  });

  describe('debtAudit', () => {
    const rule = RULES.noHandWrittenPageHeading;
    const violating = '<h1>x</h1>';
    const clean = '<PageContainer title="x" />';
    const fixtureSources = {
      '/src/features/a/Owned.jsx': violating,
      '/src/features/a/Unowned.jsx': violating,
      '/src/features/a/Fixed.jsx': clean,
      '/src/features/a/Shared.jsx': violating,
    };

    it('failsForAViolatingFileNoSliceDeclares', () => {
      const problems = auditDebt('noHandWrittenPageHeading', { ...rule, ceiling: 10 }, fixtureSources, {
        F1: { noHandWrittenPageHeading: ['/src/features/a/Owned.jsx', '/src/features/a/Shared.jsx'] },
      });
      expect(problems).toEqual(['/src/features/a/Unowned.jsx: rompe noHandWrittenPageHeading y ninguna rebanada lo declara']);
    });

    it('failsForAnEntryThatNoLongerViolates', () => {
      const problems = auditDebt('noHandWrittenPageHeading', { ...rule, ceiling: 10 }, fixtureSources, {
        F1: {
          noHandWrittenPageHeading: [
            '/src/features/a/Owned.jsx',
            '/src/features/a/Unowned.jsx',
            '/src/features/a/Shared.jsx',
            '/src/features/a/Fixed.jsx',
          ],
        },
      });
      expect(problems).toEqual(['/src/features/a/Fixed.jsx: ya no rompe noHandWrittenPageHeading, quitarlo de F1']);
    });

    it('failsForAFileDeclaredByTwoSlices', () => {
      const problems = auditDebt('noHandWrittenPageHeading', { ...rule, ceiling: 10 }, fixtureSources, {
        F1: { noHandWrittenPageHeading: ['/src/features/a/Owned.jsx', '/src/features/a/Unowned.jsx'] },
        G: { noHandWrittenPageHeading: ['/src/features/a/Owned.jsx', '/src/features/a/Shared.jsx'] },
      });
      expect(problems).toEqual(['/src/features/a/Owned.jsx: listado en F1 y G']);
    });

    it('failsWhenTheDebtGrowsPastTheCeiling', () => {
      const problems = auditDebt('noHandWrittenPageHeading', { ...rule, ceiling: 2 }, fixtureSources, {
        F1: {
          noHandWrittenPageHeading: [
            '/src/features/a/Owned.jsx',
            '/src/features/a/Unowned.jsx',
            '/src/features/a/Shared.jsx',
          ],
        },
      });
      expect(problems).toEqual(['noHandWrittenPageHeading: 3 archivos superan el techo 2']);
    });

    it('passesWhenEveryViolatorIsDeclaredOnce', () => {
      const problems = auditDebt('noHandWrittenPageHeading', { ...rule, ceiling: 3 }, fixtureSources, {
        F1: { noHandWrittenPageHeading: ['/src/features/a/Owned.jsx'] },
        G: { noHandWrittenPageHeading: ['/src/features/a/Unowned.jsx', '/src/features/a/Shared.jsx'] },
      });
      expect(problems).toEqual([]);
    });
  });
});
