import { lazyPage } from '@/routes/lazyPage';
import { PAGE_TRAIL } from '@/routes/trails';
const BroadcastListPage = lazyPage(() => import('@/features/broadcasts/pages/BroadcastListPage'), 'BroadcastListPage');
const BroadcastDetailPage = lazyPage(() => import('@/features/broadcasts/pages/BroadcastDetailPage'), 'BroadcastDetailPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['director', 'administrativo'], path: 'comunicaciones', permission: 'notification.read_broadcasts', trail: [['Comunicaciones']], element: <BroadcastListPage /> },
    { roles: ['director', 'administrativo'], path: 'comunicaciones/:broadcastId', permission: 'notification.read_broadcasts', trail: PAGE_TRAIL, element: <BroadcastDetailPage /> },
  ],
};
