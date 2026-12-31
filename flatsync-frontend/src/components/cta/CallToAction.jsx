import { ArrowUpRight } from 'lucide-react';
import { useScrollReveal } from '../../hooks/useScrollReveal';
import './CallToAction.css';

export function CallToAction({ onGetStarted }) {
  const [contentRef, isVisible] = useScrollReveal();

  return (
    <section className="cta" aria-labelledby="cta-heading">
      <img
        src="/images/night-city.webp"
        alt="Illuminated Hyderabad skyline reflected across Hussain Sagar at night"
        loading="lazy"
        decoding="async"
        className="cta__bg"
      />
      <div className="cta__overlay" aria-hidden="true" />

      <div
        ref={contentRef}
        className={`section-container cta__content reveal ${isVisible ? 'is-visible' : ''}`}
      >
        <h2 id="cta-heading" className="cta__heading">
          Ready to find your <em>flat?</em>
        </h2>
        <button
          type="button"
          className="fs-btn fs-btn--cream cta__btn"
          onClick={onGetStarted}
        >
          <span>Get started</span>
          <ArrowUpRight size={17} strokeWidth={2.2} />
        </button>
      </div>
    </section>
  );
}
