import { Home, KeyRound } from 'lucide-react';

export function TaskEmptyState({ onCreateFlat, onJoinFlat }) {
  return (
    <div className="hh-intro">
      <div className="hh-intro__head">
        <h1 className="hh-intro__title">Keep your flat running smoothly.</h1>
        <p className="hh-intro__sub">
          Create or join a flat to manage household responsibilities together.
        </p>
      </div>
      <div className="hh-intro__grid">
        <button type="button" className="hh-choice-card" onClick={onCreateFlat}>
          <span className="hh-choice-card__icon" aria-hidden="true">
            <Home size={20} strokeWidth={1.8} />
          </span>
          <span className="hh-choice-card__body">
            <span className="hh-choice-card__title">Create a Flat</span>
            <span className="hh-choice-card__desc">Set up your household and invite your flatmates.</span>
          </span>
          <span className="hh-choice-card__cta">Create a Flat →</span>
        </button>

        <button type="button" className="hh-choice-card" onClick={onJoinFlat}>
          <span className="hh-choice-card__icon" aria-hidden="true">
            <KeyRound size={20} strokeWidth={1.8} />
          </span>
          <span className="hh-choice-card__body">
            <span className="hh-choice-card__title">Join a Flat</span>
            <span className="hh-choice-card__desc">Enter an invitation code or open a shared invite link.</span>
          </span>
          <span className="hh-choice-card__cta">Join a Flat →</span>
        </button>
      </div>
    </div>
  );
}
