import { workflowSteps } from '../../data/features';
import { useScrollReveal } from '../../hooks/useScrollReveal';
import './HowItWorks.css';

function WorkflowStep({ step, index }) {
  const [ref, isVisible] = useScrollReveal();
  const delayClass = index === 1 ? 'reveal-delay-1' : index === 2 ? 'reveal-delay-2' : '';

  return (
    <li
      ref={ref}
      className={`hiw__step reveal ${delayClass} ${isVisible ? 'is-visible' : ''}`}
    >
      <span className="hiw__step-num">{step.number}</span>
      <div className="hiw__step-body">
        <h3 className="hiw__step-title">{step.title}</h3>
        <p className="hiw__step-desc">{step.description}</p>
      </div>
    </li>
  );
}

export function HowItWorks() {
  const [mediaRef, mediaVisible] = useScrollReveal();
  const [headerRef, headerVisible] = useScrollReveal();

  return (
    <section
      id="how-it-works"
      className="hiw"
      aria-labelledby="hiw-heading"
    >
      <div className="section-container hiw__grid">
        <div
          ref={mediaRef}
          className={`hiw__media reveal ${mediaVisible ? 'is-visible' : ''}`}
        >
          <img
            src="/images/shared-living.webp"
            alt="Wooden table with apartment keys, bowl of oranges and handwritten weekly grocery list"
            loading="lazy"
            decoding="async"
            className="hiw__img"
          />
        </div>

        <div className="hiw__content">
          <header
            ref={headerRef}
            className={`hiw__header reveal ${headerVisible ? 'is-visible' : ''}`}
          >
            <p className="section-eyebrow">HOW IT WORKS</p>
            <h2 id="hiw-heading" className="section-heading">
              Make your <em>move.</em>
            </h2>
          </header>

          <ol className="hiw__steps">
            {workflowSteps.map((step, index) => (
              <WorkflowStep key={step.number} step={step} index={index} />
            ))}
          </ol>
        </div>
      </div>
    </section>
  );
}
