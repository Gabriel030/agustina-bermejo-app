import { lazyPage } from '@/routes/lazyPage';
const NewsManagement = lazyPage(() => import('@/features/news/pages/NewsManagement'), 'NewsManagement');

export const routes = {
  public: [],
  shared: [],
  role: [{ roles: ['administrativo', 'director'], path: 'gestion-de-novedades', permission: 'news.manage', trail: [['Novedades']], element: <NewsManagement /> }],
};
