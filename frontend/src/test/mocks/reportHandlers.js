import { http, HttpResponse } from 'msw';
import { reportCatalog } from '@/test/fixtures/reports';

const API = 'http://localhost:8080';

export const reportHandlers = [http.get(`${API}/reports/catalog`, () => HttpResponse.json(reportCatalog()))];
