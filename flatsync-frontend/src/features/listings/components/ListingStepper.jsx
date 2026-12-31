import { Check } from 'lucide-react';
import { motion } from 'framer-motion';
import { LISTING_STEPS, STEP_INDEX_BY_ID } from '../constants/listingSteps';
import { MOTION_EASE } from '../../../animations/motionConfig';
import '../styles/listingStepper.css';

/**
 * Minimal horizontal 5-step stepper with thin underline progress.
 * Space | Location & Rent | Features | Photos | Review
 */
export function ListingStepper({
  activeStepId,
  stepCompletion = {},
  stepErrors = {},
  maxVisitedIndex = 0,
  onSelectStep,
}) {
  const activeIdx = STEP_INDEX_BY_ID[activeStepId] ?? 0;

  return (
    <nav className="lsw-stepper" aria-label="Listing creation progress">
      {/* Desktop horizontal underline stepper */}
      <ol className="lsw-stepper__desktop">
        {LISTING_STEPS.map((step, idx) => {
          const isCurrent = idx === activeIdx;
          const isComplete = Boolean(stepCompletion[step.enumKey]) && !isCurrent;
          const hasError = Boolean(stepErrors[step.enumKey]?.length);
          const reachable = idx <= Math.max(maxVisitedIndex, activeIdx) || isComplete || !step.required;

          return (
            <li key={step.id} className="lsw-stepper__item">
              <button
                type="button"
                className={`lsw-stepper__btn ${isCurrent ? 'is-current' : ''} ${isComplete ? 'is-complete' : ''} ${hasError ? 'has-error' : ''}`}
                aria-current={isCurrent ? 'step' : undefined}
                disabled={!reachable}
                onClick={() => reachable && onSelectStep(step.id)}
              >
                <span className="lsw-stepper__top">
                  <span className="lsw-stepper__circle" aria-hidden="true">
                    {isComplete ? (
                      <motion.span
                        initial={{ scale: 0.5, opacity: 0 }}
                        animate={{ scale: 1, opacity: 1 }}
                        transition={{ duration: 0.18 }}
                        style={{ display: 'inline-flex' }}
                      >
                        <Check size={12} strokeWidth={3} />
                      </motion.span>
                    ) : (
                      idx + 1
                    )}
                  </span>
                  <span className="lsw-stepper__label">{step.shortLabel}</span>
                </span>

                <span className="lsw-stepper__bar" aria-hidden="true">
                  <motion.span
                    className="lsw-stepper__bar-fill"
                    initial={false}
                    animate={{
                      scaleX: isCurrent || isComplete ? 1 : 0,
                      backgroundColor: isCurrent ? '#FF6855' : isComplete ? '#262B31' : '#DDE1E5',
                    }}
                    transition={{ duration: 0.28, ease: MOTION_EASE }}
                    style={{ transformOrigin: 'left center' }}
                  />
                </span>
              </button>
            </li>
          );
        })}
      </ol>

      {/* Mobile compact stepper */}
      <div className="lsw-stepper__mobile">
        <div className="lsw-stepper__mobile-head">
          <span className="lsw-stepper__mobile-name">{LISTING_STEPS[activeIdx]?.shortLabel}</span>
          <span className="lsw-stepper__mobile-dots" aria-hidden="true">
            {LISTING_STEPS.map((step, idx) => {
              const isCurrent = idx === activeIdx;
              const isComplete = Boolean(stepCompletion[step.enumKey]) && !isCurrent;
              return (
                <button
                  key={step.id}
                  type="button"
                  tabIndex={-1}
                  className={`lsw-stepper__dot ${isCurrent ? 'is-current' : ''} ${isComplete ? 'is-complete' : ''}`}
                  aria-label={step.shortLabel}
                  disabled={idx > Math.max(maxVisitedIndex, activeIdx) && !isComplete}
                  onClick={() => onSelectStep(step.id)}
                />
              );
            })}
          </span>
        </div>
        <div className="lsw-stepper__mobile-track" aria-hidden="true">
          <motion.div
            className="lsw-stepper__mobile-fill"
            initial={false}
            animate={{ width: `${((activeIdx + 1) / LISTING_STEPS.length) * 100}%` }}
            transition={{ duration: 0.28, ease: MOTION_EASE }}
          />
        </div>
      </div>
    </nav>
  );
}
