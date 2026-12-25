import { createElement } from 'react';
import { Route, Routes } from 'react-router-dom';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { GradingRuleSetEditorPage } from '@/features/evaluation/pages/GradingRuleSetEditorPage';
import { GradingRuleSetListPage } from '@/features/evaluation/pages/GradingRuleSetListPage';
import { GradingRuleSetNewPage } from '@/features/evaluation/pages/GradingRuleSetNewPage';

export const API = 'http://localhost:8080';
export const BASE_PATH = '/director/reglas-de-aprobacion';
export const MANAGER_PERMISSION_CODES = ['evaluation.read_evaluation_settings', 'evaluation.manage_grading_rules'];
export const READER_PERMISSION_CODES = ['evaluation.read_evaluation_settings'];

export function mockPermissionCodes(permissionCodes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })));
}

function ProbarPlaceholder() {
  return createElement('h1', null, 'Probar reglas de aprobación');
}

export function renderGradingRuleSetScreens(path = BASE_PATH) {
  return renderWithProviders(
    createElement(
      Routes,
      null,
      createElement(Route, { path: BASE_PATH, element: createElement(GradingRuleSetListPage) }),
      createElement(Route, { path: `${BASE_PATH}/nuevo`, element: createElement(GradingRuleSetNewPage) }),
      createElement(Route, { path: `${BASE_PATH}/probar`, element: createElement(ProbarPlaceholder) }),
      createElement(Route, { path: `${BASE_PATH}/:id`, element: createElement(GradingRuleSetEditorPage) }),
    ),
    { route: path },
  );
}
