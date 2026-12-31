import { STEP_LABELS } from '../../preferences/constants/profileOptions';

export function OnboardingProgress({ activeSteps, currentStep }) {
  const currentIndex = Math.max(0, activeSteps.indexOf(currentStep));
  const total = activeSteps.length;

  return (
    <div className="ob-progress" role="region" aria-label="Onboarding progress">
      <div className="ob-progress__meta">
        <span>
          Step {currentIndex + 1} of {total} · {STEP_LABELS[currentStep] || currentStep}
        </span>
        <span>{Math.round(((currentIndex + 1) / total) * 100)}%</span>
      </div>
      <div className="ob-progress__steps">
        {activeSteps.map((step, index) => {
          const isDone = index < currentIndex;
          const isCurrent = index === currentIndex;
          return (
            <div
              key={step}
              className={`ob-progress__item ${isDone ? 'is-done' : ''} ${isCurrent ? 'is-current' : ''}`}
            >
              <div className="ob-progress__track">
                <div className="ob-progress__fill" />
              </div>
              <span className="ob-progress__label">{STEP_LABELS[step]}</span>
            </div>
          );
        })}
      </div>
    </div>
  );
}
