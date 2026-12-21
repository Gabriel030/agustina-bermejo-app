import { http, HttpResponse } from 'msw';
import { managedNewsItems, newsItem } from '@/test/mocks/newsItemHandlers';

const API = 'http://localhost:8080';
const PUBLISHED_LIMIT = 5;

export function newsItemBrowserHandlers() {
  let items = managedNewsItems.map((item) => ({ ...item }));
  let nextId = 100;
  const find = (params) => items.find((item) => item.id === Number(params.id));
  const replace = (updated) => {
    items = items.map((item) => (item.id === updated.id ? updated : item));
    return HttpResponse.json(updated);
  };
  const now = () => new Date().toISOString().slice(0, 19);

  return [
    http.get(`${API}/news-items`, () => HttpResponse.json(items)),
    http.get(`${API}/me/news-items`, () =>
      HttpResponse.json(items.filter((item) => item.status === 'PUBLISHED').map(({ id, title, body, linkUrl }) => ({ id, title, body, linkUrl }))),
    ),
    http.post(`${API}/news-items`, async ({ request }) => {
      const body = await request.json();
      const created = newsItem({ audience: ['ALUMNO'], ...body, id: nextId++, displayOrder: Math.min(0, ...items.map((item) => item.displayOrder)) - 1, createdAt: now(), updatedAt: now() });
      items = [...items, created];
      return HttpResponse.json(created, { status: 201 });
    }),
    http.put(`${API}/news-items/order`, async ({ request }) => {
      const { ids } = await request.json();
      const position = (item) => (ids.includes(item.id) ? ids.indexOf(item.id) + 1 : ids.length + item.displayOrder);
      items = items.map((item) => ({ ...item, displayOrder: position(item) })).sort((a, b) => a.displayOrder - b.displayOrder);
      return HttpResponse.json(items);
    }),
    http.put(`${API}/news-items/:id`, async ({ request, params }) => {
      const body = await request.json();
      return replace({ ...find(params), ...body, updatedAt: now() });
    }),
    http.post(`${API}/news-items/:id/publish`, ({ params }) => {
      if (items.filter((item) => item.status === 'PUBLISHED').length >= PUBLISHED_LIMIT) {
        return HttpResponse.json(
          { code: 'PUBLISHED_NEWS_ITEM_LIMIT_REACHED', requestId: 'req-mock-0002', retryable: false, violations: [] },
          { status: 409 },
        );
      }
      return replace({ ...find(params), status: 'PUBLISHED', publishedAt: now(), updatedAt: now() });
    }),
    http.post(`${API}/news-items/:id/withdraw`, ({ params }) => replace({ ...find(params), status: 'DRAFT', publishedAt: null, updatedAt: now() })),
    http.delete(`${API}/news-items/:id`, ({ params }) => {
      items = items.filter((item) => item.id !== Number(params.id));
      return new HttpResponse(null, { status: 204 });
    }),
  ];
}
