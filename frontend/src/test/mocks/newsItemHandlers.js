import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

export const myNewsItem = (overrides = {}) => ({
  id: 1,
  title: 'Muestra anual de producciones',
  body: 'Viernes 18 a las 19:00 en el auditorio. Entrada libre.',
  linkUrl: null,
  ...overrides,
});

export const newsItemHandlers = [http.get(`${API}/me/news-items`, () => HttpResponse.json([]))];
