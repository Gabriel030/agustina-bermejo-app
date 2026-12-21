import { fixupPluginRules } from '@eslint/compat'
import js from '@eslint/js'
import globals from 'globals'
import react from 'eslint-plugin-react'
import reactHooks from 'eslint-plugin-react-hooks'
import reactRefresh from 'eslint-plugin-react-refresh'
import { defineConfig, globalIgnores } from 'eslint/config'
import { RAW_ELEMENT_EXCEPTIONS, localPlugin } from './eslint-rules/raw-elements.js'
import { RAW_BUTTON_EXCEPTIONS, noRawButtonRule } from './eslint-rules/raw-button.js'

const FEATURES = [
  'identity',
  'academic-structure',
  'enrollment',
  'attendance',
  'evaluation',
  'billing',
  'graduation',
  'reports',
  'announcements',
  'notifications',
  'workspace',
  'audit',
  'backups',
  'broadcasts',
  'data-import',
  'institution',
  'permissions',
  'platform',
  'schedule',
]

const boundaryMessage = 'Una feature solo puede importar de otra a través de su index.js.'

const featureBoundaryRules = FEATURES.map((feature) => ({
  files: [`src/features/${feature}/**/*.{js,jsx}`],
  ignores: ['src/features/*/routes.jsx'],
  rules: {
    'no-restricted-imports': [
      'warn',
      {
        patterns: [
          {
            group: ['@/features/*/**', `!@/features/${feature}/**`, '!@/features/*/index', '!@/features/*/index.js'],
            message: boundaryMessage,
          },
        ],
      },
    ],
  },
}))

export default defineConfig([
  globalIgnores(['dist', 'dist-mock', '.lighthouseci', 'scripts/__fixtures__']),
  {
    files: ['scripts/**/*.js', 'eslint-rules/**/*.js'],
    languageOptions: { globals: globals.node },
  },
  {
    files: ['**/*.{js,jsx}'],
    extends: [
      js.configs.recommended,
      { ...react.configs.flat.recommended, plugins: { react: fixupPluginRules(react) } },
      reactHooks.configs.flat.recommended,
      reactRefresh.configs.vite,
    ],
    languageOptions: {
      ecmaVersion: 2020,
      globals: globals.browser,
      parserOptions: {
        ecmaVersion: 'latest',
        ecmaFeatures: { jsx: true },
        sourceType: 'module',
      },
    },
    settings: {
      react: { version: 'detect' },
    },
    rules: {
      'no-unused-vars': ['error', { varsIgnorePattern: '^[A-Z_]' }],
      // React 19 con el runtime automático de JSX no requiere "React" en scope.
      'react/react-in-jsx-scope': 'off',
      'react/prop-types': 'off',
    },
  },
  {
    // Las primitivas de shadcn/ui (generadas, no editadas a mano) exportan
    // variantes/constantes junto al componente — patrón estándar de shadcn,
    // no aplica la regla de fast-refresh de un-solo-export-de-componente.
    files: ['src/components/ui/**/*.jsx', 'src/context/**/*.jsx'],
    rules: {
      'react-refresh/only-export-components': 'off',
    },
  },
  {
    files: [
      'src/context/AuthContext.jsx',
      'src/features/attendance/pages/DocenteTomarAsistencia.jsx',
      'src/features/attendance/hooks/useTakeAttendanceForm.js',
      'src/features/billing/dashboard/OfferCombobox.jsx',
      'src/features/billing/account-statements/StudentAccount.jsx',
    ],
    rules: {
      'react-hooks/set-state-in-effect': 'off',
    },
  },
  {
    files: ['src/features/billing/components/MonthPicker.jsx'],
    rules: {
      'react-hooks/refs': 'off',
    },
  },
  {
    files: ['src/features/*/routes.jsx', 'src/routes/*.jsx'],
    rules: {
      'react-refresh/only-export-components': 'off',
    },
  },
  ...featureBoundaryRules,
  {
    files: ['src/**/*.{js,jsx}'],
    ignores: ['src/components/charts/**'],
    rules: {
      'no-restricted-syntax': [
        'error',
        ...[
          'ImportDeclaration',
          'ExportNamedDeclaration',
          'ExportAllDeclaration',
          'ImportExpression',
        ].map((node) => ({
          selector: `${node}[source.value=/^recharts(\\x2f.*)?$/]`,
          message: 'Importá los gráficos desde @/components/charts; recharts solo se usa dentro de ese directorio.',
        })),
      ],
    },
  },
  {
    files: ['src/**/*.{js,jsx}'],
    ignores: ['src/components/ui/**', '**/*.test.{js,jsx}', ...RAW_ELEMENT_EXCEPTIONS],
    plugins: { local: localPlugin },
    rules: { 'local/no-raw-elements': 'error' },
  },
  {
    files: ['src/**/*.{js,jsx}'],
    ignores: ['src/components/ui/**', '**/*.test.{js,jsx}', ...RAW_BUTTON_EXCEPTIONS],
    plugins: { guard: { rules: { 'no-raw-button': noRawButtonRule } } },
    rules: { 'guard/no-raw-button': 'error' },
  },
  {
    files: ['src/components/**/*.{js,jsx}', 'src/lib/**/*.{js,jsx}'],
    ignores: ['**/*.test.{js,jsx}', 'src/components/TopHeader.jsx'],
    rules: {
      'no-restricted-imports': [
        'warn',
        {
          patterns: [
            {
              group: ['@/features/**'],
              message: 'components y lib no pueden importar de features.',
            },
          ],
        },
      ],
    },
  },
  {
    files: ['src/layouts/**/*.{js,jsx}', 'src/components/TopHeader.jsx'],
    ignores: ['**/*.test.{js,jsx}'],
    rules: {
      'no-restricted-imports': [
        'warn',
        {
          patterns: [
            {
              group: ['@/features/**', '!@/features/*', '!@/features/*/index', '!@/features/*/index.js'],
              message: 'layouts y la cabecera solo pueden importar de features a través de su index.js.',
            },
          ],
        },
      ],
    },
  },
])
