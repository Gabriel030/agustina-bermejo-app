import { lazyPage } from '@/routes/lazyPage';
const ReleaseNotesPage = lazyPage(() => import('@/features/release-notes/pages/ReleaseNotesPage'), 'ReleaseNotesPage');

export const routes = {
  public: [],
  shared: [{ path: '/novedades', trail: [['Novedades']], element: <ReleaseNotesPage /> }],
  role: [],
};
