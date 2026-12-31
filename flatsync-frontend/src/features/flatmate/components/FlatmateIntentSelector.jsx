import { Check, DoorOpen, House, Search } from 'lucide-react';

const INTENTS = [
  {
    value: 'HAS_FLAT',
    title: 'I have a flat',
    desc: 'Share an available room or bed in my place.',
    Icon: House,
  },
  {
    value: 'NEEDS_ROOM',
    title: 'I need a room',
    desc: 'Join an existing flat with compatible people.',
    Icon: DoorOpen,
  },
  {
    value: 'SEARCH_TOGETHER',
    title: "Let's find together",
    desc: 'Team up and search for a flat together.',
    Icon: Search,
  },
];

export function FlatmateIntentSelector({ value, onChange }) {
  return (
    <div className="fm-intent-grid" role="radiogroup" aria-label="Discovery intent">
      {INTENTS.map(({ value: optVal, title, desc, Icon }) => {
        const selected = value === optVal;
        return (
          <button
            key={optVal}
            type="button"
            role="radio"
            aria-checked={selected}
            className={`fm-intent-card ${selected ? 'is-selected' : ''}`}
            onClick={() => onChange?.(optVal)}
          >
            <div className="fm-intent-card__head">
              <span className="fm-intent-card__icon" aria-hidden="true">
                <Icon size={18} strokeWidth={1.85} />
              </span>
              <span className={`fm-intent-card__check ${selected ? 'is-selected' : ''}`} aria-hidden="true">
                {selected && <Check size={12} strokeWidth={3} />}
              </span>
            </div>
            <strong className="fm-intent-card__title">{title}</strong>
            <span className="fm-intent-card__desc">{desc}</span>
          </button>
        );
      })}
    </div>
  );
}
