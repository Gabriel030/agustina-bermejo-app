import { Link } from 'react-router-dom';
import { ArrowRight, Megaphone } from 'lucide-react';
import { HeroSlider } from '@/components/HeroSlider';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/Skeleton';
import { useMyNewsItems } from '@/features/news/hooks/useMyNewsItems';

const LINK_CLASS = 'mt-1.5 max-sm:h-11 max-sm:w-full';

function NewsLink({ item }) {
  if (!item.linkUrl) return null;
  const label = `Ver más: ${item.title}`;
  return (
    <Button asChild variant="primary" size="lg" className={LINK_CLASS}>
      {item.linkUrl.startsWith('/') ? (
        <Link to={item.linkUrl} aria-label={label}>
          Ver más
          <ArrowRight className="size-4" aria-hidden="true" />
        </Link>
      ) : (
        <a href={item.linkUrl} target="_blank" rel="noopener noreferrer" aria-label={`${label} (se abre en otra pestaña)`}>
          Ver más
          <ArrowRight className="size-4" aria-hidden="true" />
        </a>
      )}
    </Button>
  );
}

export function NewsSlide({ item }) {
  return (
    <div className="flex min-w-0 flex-col items-start gap-2.5">
      <span className="inline-flex items-center gap-1.5 text-size-12 font-bold tracking-wider text-accent-ink uppercase">
        <Megaphone className="size-4 shrink-0" aria-hidden="true" />
        Novedad del instituto
      </span>
      <h2 className="font-heading text-size-20 leading-tight font-bold text-ink [overflow-wrap:anywhere] md:text-size-26">{item.title}</h2>
      <p className="m-0 max-w-prose text-size-14 text-ink-soft [overflow-wrap:anywhere]">{item.body}</p>
      <NewsLink item={item} />
    </div>
  );
}

export function NewsCarousel() {
  const { data, isLoading } = useMyNewsItems();
  if (isLoading) return <Skeleton className="h-61 w-full rounded-card md:h-67" />;
  const items = data ?? [];
  if (items.length === 0) return null;
  const slides = items.map((item) => ({ key: item.id, tone: 'accent', content: <NewsSlide item={item} /> }));
  return <HeroSlider label="Novedades del instituto" slides={slides} />;
}
