import { useId } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Clock, Sparkles, Users } from 'lucide-react';
import { HeroSlider } from '@/components/HeroSlider';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { useCatalogHero } from '@/features/enrollment/hooks/useCatalogHero';
import { AREA_LABELS, LEVEL_LABELS } from '@/features/enrollment/lib/catalogOffering';
import {
  describeRemainingSeats,
  describeSessionDate,
} from '@/features/enrollment/lib/informativeSessions';

export const INFORMATIVE_SESSIONS_PATH = '/alumno/reuniones-informativas';

const SESSION_MODALITY_LABELS = { ONLINE: 'Online', IN_PERSON: 'Presencial' };
const HIDDEN_LEVEL = 'UNDERGRADUATE';
const DISABLED_CTA_CLASS =
  'cursor-not-allowed border-border bg-(--disabled-bg) text-(--disabled-fg) shadow-none hover:bg-(--disabled-bg) hover:shadow-none';
const CTA_CLASS = 'mt-1.5 max-sm:h-11 max-sm:w-full';

const TONE_STYLES = {
  accent: { eyebrow: 'text-accent-ink', datum: 'text-accent-ink', datumSurface: 'bg-surface' },
  highlight: { eyebrow: 'text-highlight-ink', datum: 'text-highlight-ink', datumSurface: 'bg-surface' },
  surface: { eyebrow: 'text-accent-ink', datum: 'text-accent-ink', datumSurface: 'bg-accent-soft' },
};

function HeroSlideLayout({ tone, icon: Icon, eyebrow, title, meta, action, datum }) {
  const styles = TONE_STYLES[tone];
  return (
    <>
      <div className="flex min-w-0 flex-col items-start gap-2.5">
        <span className={`inline-flex items-center gap-1.5 text-size-12 font-bold tracking-wider uppercase ${styles.eyebrow}`}>
          <Icon className="size-4 shrink-0" aria-hidden="true" />
          {eyebrow}
        </span>
        <h2 className="font-heading text-size-20 leading-tight font-bold text-ink md:text-size-26">{title}</h2>
        <div className="flex flex-wrap items-center gap-x-2 gap-y-1.5 text-size-13 text-ink-soft">{meta}</div>
        {action}
      </div>
      {datum && (
        <div
          className={`flex w-full items-baseline gap-2.5 rounded-card px-3.5 py-2.5 sm:w-auto sm:min-w-32 sm:flex-col sm:items-center sm:justify-center sm:gap-1 sm:px-5 sm:py-3.5 sm:text-center ${styles.datumSurface}`}
        >
          <span className={`font-heading text-size-22 leading-none font-bold tabular-nums sm:text-size-greeting ${styles.datum}`}>
            {datum.big}
          </span>
          <span className="text-size-12 font-semibold tracking-wider text-ink-soft uppercase">{datum.small}</span>
        </div>
      )}
    </>
  );
}

function programMeta(program, tone) {
  const pillSurface = tone === 'surface' ? undefined : 'bg-surface';
  const levelLabel = program.level === HIDDEN_LEVEL ? null : LEVEL_LABELS[program.level];
  const areaLabel = AREA_LABELS[program.area];
  const details = [program.duration, program.modality].filter(Boolean).join(' · ');
  return [
    levelLabel && (
      <StatusPill key="level" tone="neutral" className={pillSurface}>
        {levelLabel}
      </StatusPill>
    ),
    areaLabel && (
      <StatusPill key="area" tone="accent" className={pillSurface}>
        {areaLabel}
      </StatusPill>
    ),
    details && <span key="details">{details}</span>,
  ];
}

function ProgramCta({ program, label }) {
  return (
    <Button asChild variant="primary" size="lg" className={CTA_CLASS}>
      <Link to={program.to} aria-label={`${label}: ${program.name}`}>
        {label}
        <ArrowRight aria-hidden="true" />
      </Link>
    </Button>
  );
}

function DeadlineSlide({ slide }) {
  const { program } = slide;
  return (
    <HeroSlideLayout
      tone="highlight"
      icon={Clock}
      eyebrow="Inscripciones cierran"
      title={program.name}
      meta={programMeta(program, 'highlight')}
      action={<ProgramCta program={program} label="Inscribirme ahora" />}
      datum={{ big: slide.dateLabel, small: slide.daysLabel }}
    />
  );
}

function NewProgramSlide({ slide }) {
  const { program } = slide;
  const meta = programMeta(program, 'accent');
  meta.push(<span key="age">{slide.ageLabel}</span>);
  const datum = program.totalYears
    ? { big: program.totalYears, small: `${program.totalYears === 1 ? 'año' : 'años'} de duración` }
    : null;
  return (
    <HeroSlideLayout
      tone="accent"
      icon={Sparkles}
      eyebrow="Nueva carrera"
      title={program.name}
      meta={meta}
      action={<ProgramCta program={program} label="Ver carrera" />}
      datum={datum}
    />
  );
}

function SessionSeatsPill({ session, full }) {
  if (full) return <StatusPill tone="danger">Completa</StatusPill>;
  if (session.registeredByMe) return <StatusPill tone="success">Ya reservaste</StatusPill>;
  return <StatusPill tone="success">{describeRemainingSeats(session)}</StatusPill>;
}

function SessionCta({ session, full }) {
  const reasonId = useId();
  if (full) {
    return (
      <div className="mt-1.5 flex flex-col items-start gap-1.5 max-sm:w-full">
        <Button
          variant="primary"
          size="lg"
          aria-disabled="true"
          aria-describedby={reasonId}
          onClick={(event) => event.preventDefault()}
          className={`${DISABLED_CTA_CLASS} max-sm:h-11 max-sm:w-full`}
        >
          Reservar mi lugar
        </Button>
        <span id={reasonId} className="text-size-13 font-semibold text-danger-ink">
          Esta charla ya no tiene lugares.
        </span>
      </div>
    );
  }
  return (
    <Button asChild variant="primary" size="lg" className={CTA_CLASS}>
      <Link to={INFORMATIVE_SESSIONS_PATH}>
        {session.registeredByMe ? 'Ver mi reserva' : 'Reservar mi lugar'}
        <ArrowRight aria-hidden="true" />
      </Link>
    </Button>
  );
}

function SessionSlide({ slide }) {
  const { session, full } = slide;
  const date = describeSessionDate(session.scheduledAt);
  const weekday = `${date.weekdayShort.charAt(0).toUpperCase()}${date.weekdayShort.slice(1)}`;
  const modalityLabel = SESSION_MODALITY_LABELS[session.modality];
  return (
    <HeroSlideLayout
      tone="surface"
      icon={Users}
      eyebrow="Charla informativa"
      title={session.title}
      meta={[
        modalityLabel && (
          <StatusPill key="modality" tone="neutral">
            {modalityLabel}
          </StatusPill>
        ),
        <SessionSeatsPill key="seats" session={session} full={full} />,
        session.modality === 'IN_PERSON' && session.location && <span key="location">{session.location}</span>,
      ]}
      action={<SessionCta session={session} full={full} />}
      datum={{ big: date.day, small: `${date.monthShort} · ${weekday} ${date.time}` }}
    />
  );
}

const SLIDE_STRATEGIES = {
  deadline: { tone: 'highlight', Slide: DeadlineSlide },
  session: { tone: 'surface', Slide: SessionSlide },
  new: { tone: 'accent', Slide: NewProgramSlide },
};

function HeroSkeleton() {
  return (
    <div
      role="status"
      aria-label="Cargando novedades"
      className="flex min-h-52 flex-col justify-center gap-3 rounded-card border border-border bg-surface px-4 py-5 sm:px-8 sm:py-7"
    >
      <Skeleton className="h-3.5 w-36" />
      <Skeleton className="h-7 w-2/3" />
      <Skeleton className="h-5 w-1/2" />
      <Skeleton className="h-9 w-44" />
    </div>
  );
}

export function CatalogHero({ items }) {
  const { slides, isLoading, hasSession } = useCatalogHero(items);
  if (isLoading) return hasSession ? <HeroSkeleton /> : null;
  return (
    <HeroSlider
      label="Novedades de la oferta académica"
      slides={slides.map((slide) => {
        const { tone, Slide } = SLIDE_STRATEGIES[slide.kind];
        return { key: slide.key, tone, content: <Slide slide={slide} /> };
      })}
    />
  );
}
