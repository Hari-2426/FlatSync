import { Check, Eye, EyeOff } from 'lucide-react';

const OPTIONS = [
  {
    value: 'VISIBLE',
    title: 'Make me visible',
    description: 'Other flatmates can discover your profile and send you connection requests.',
    Icon: Eye,
  },
  {
    value: 'HIDDEN',
    title: 'Browse privately',
    description: 'Explore other flatmates without appearing in discovery.',
    Icon: EyeOff,
  },
];

export function VisibilitySelectionCards({ value = null, onChange, disabled = false }) {
  return (
    <div className="fm-vis-cards" role="radiogroup" aria-label="Flatmate discovery visibility">
      {OPTIONS.map(({ value: optVal, title, description, Icon }) => {
        const selected = value === optVal;
        return (
          <button
            key={optVal}
            type="button"
            role="radio"
            aria-checked={selected}
            disabled={disabled}
            className={`fm-vis-choice ${selected ? 'is-selected' : ''} ${optVal === 'VISIBLE' ? 'is-opt-visible' : 'is-opt-hidden'}`}
            onClick={() => onChange?.(optVal)}
          >
            <div className="fm-vis-choice__top">
              <span className="fm-vis-choice__icon" aria-hidden="true">
                <Icon size={18} strokeWidth={1.9} />
              </span>
              <span className={`fm-vis-choice__radio ${selected ? 'is-selected' : ''}`} aria-hidden="true">
                {selected && <Check size={11} strokeWidth={3} />}
              </span>
            </div>
            <strong className="fm-vis-choice__title">{title}</strong>
            <span className="fm-vis-choice__desc">{description}</span>
          </button>
        );
      })}
    </div>
  );
}
