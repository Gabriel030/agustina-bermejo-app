import { PageContainer } from '@/components/PageContainer';

export function EmbeddablePage({ embedded = false, action, children, ...pageProps }) {
  if (!embedded) {
    return (
      <PageContainer action={action} {...pageProps}>
        {children}
      </PageContainer>
    );
  }
  return (
    <div className="flex min-w-0 flex-col gap-4">
      {action && <div className="flex justify-end">{action}</div>}
      {children}
    </div>
  );
}
