import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

export const myNewsItem = (overrides = {}) => ({
  id: 1,
  title: 'Muestra anual de producciones',
  body: 'Viernes 18 a las 19:00 en el auditorio. Entrada libre.',
  linkUrl: null,
  ...overrides,
});

export const newsItemHandlers = [http.get(`${API}/me/news-items`, () => HttpResponse.json([])), http.get(`${API}/news-items`, () => HttpResponse.json([]))];

export const newsItem = (overrides = {}) => ({
  id: 1,
  title: 'Muestra anual de producciones',
  body: 'Viernes 18 a las 19:00 en el auditorio. Entrada libre.',
  linkUrl: null,
  status: 'DRAFT',
  publishedAt: null,
  displayOrder: 1,
  visibleFrom: null,
  visibleUntil: null,
  audience: ['ALUMNO'],
  createdAt: '2026-12-10T09:00:00',
  updatedAt: '2026-12-12T10:30:00',
  ...overrides,
});

export const managedNewsItems = [
  newsItem({ id: 1, displayOrder: 1, title: 'Muestra anual de producciones', status: 'PUBLISHED', publishedAt: '2026-12-11T08:00:00', linkUrl: 'https://instituto.example/muestra' }),
  newsItem({ id: 2, displayOrder: 2, title: 'Inscripciones 2027 abiertas', status: 'PUBLISHED', publishedAt: '2026-12-11T08:05:00', linkUrl: '/alumno/mis-carreras', updatedAt: '2026-12-13T10:30:00' }),
  newsItem({ id: 3, displayOrder: 3, title: 'Cierre de oficinas por fiestas', updatedAt: '2026-12-14T10:30:00' }),
];

export const newsItemsListHandler = (items) => http.get(`${API}/news-items`, () => HttpResponse.json(items));
