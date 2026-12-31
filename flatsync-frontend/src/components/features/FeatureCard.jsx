import { ArrowRight } from 'lucide-react';
import { useScrollReveal } from '../../hooks/useScrollReveal';

export function FeatureCard({ feature, delayClass = '', onOpenModal }) {
  const [ref, isVisible] = useScrollReveal();

  return (
    <article
      ref={ref}
      className={`feature-card reveal ${delayClass} ${isVisible ? 'is-visible' : ''}`}
    >
      <button
        type="button"
        className="feature-card__media"
        onClick={() => onOpenModal(feature.modal)}
        aria-label={`${feature.title}: ${feature.actionLabel}`}
      >
        <img
          src={feature.image}
          alt={feature.alt}
          loading="lazy"
          decoding="async"
          style={{ objectPosition: feature.imagePosition }}
          className="feature-card__img"
        />
      </button>

      <div className="feature-card__body">
        <h3 className="feature-card__title">{feature.title}</h3>
        <p className="feature-card__desc">{feature.description}</p>
        <button
          type="button"
          className="feature-card__link"
          onClick={() => onOpenModal(feature.modal)}
        >
          <span>{feature.actionLabel}</span>
          <ArrowRight size={16} strokeWidth={2} />
        </button>
      </div>
    </article>
  );
}
