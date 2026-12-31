import { featuresData } from '../../data/features';
import { useScrollReveal } from '../../hooks/useScrollReveal';
import { FeatureCard } from './FeatureCard';
import './Features.css';

const delayClasses = ['', 'reveal-delay-1', 'reveal-delay-2'];

export function Features({ onOpenModal }) {
  const [headerRef, headerVisible] = useScrollReveal();

  return (
    <section id="features" className="features" aria-labelledby="features-heading">
      <div className="section-container features__container">
        <header
          ref={headerRef}
          className={`features__header reveal ${headerVisible ? 'is-visible' : ''}`}
        >
          <p className="section-eyebrow">WHAT WE DO</p>
          <h2 id="features-heading" className="section-heading features__heading">
            From flat hunting to <em>living together.</em>
          </h2>
          <p className="section-lead features__lead">
            FlatSync helps you find a home, choose who to share it with and
            organise everyday life after you move in.
          </p>
        </header>

        <div className="features__grid">
          {featuresData.map((feature, index) => (
            <FeatureCard
              key={feature.id}
              feature={feature}
              delayClass={delayClasses[index] || ''}
              onOpenModal={onOpenModal}
            />
          ))}
        </div>
      </div>
    </section>
  );
}
