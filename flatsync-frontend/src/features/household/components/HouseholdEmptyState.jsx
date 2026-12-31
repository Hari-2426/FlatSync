import { Home, KeyRound, Plus } from 'lucide-react';

export function HouseholdEmptyState({ onCreate, onJoin }) {
  return (
    <div className="hh-intro">
      <div className="hh-intro__head">
        <h1 className="hh-intro__title">Make living together simpler.</h1>
        <p className="hh-intro__sub">
          Create a shared space for your flatmates or join an existing household.
        </p>
      </div>

      <div className="hh-intro__grid">
        <button type="button" className="hh-choice-card" onClick={onCreate}>
          <span className="hh-choice-card__icon" aria-hidden="true">
            <Plus size={22} strokeWidth={1.9} />
          </span>
          <div className="hh-choice-card__body">
            <strong className="hh-choice-card__title">Create a Flat</strong>
            <span className="hh-choice-card__desc">
              Set up your flat and invite the people you live with.
            </span>
          </div>
          <span className="hh-choice-card__cta">Create flat</span>
        </button>

        <button type="button" className="hh-choice-card" onClick={onJoin}>
          <span className="hh-choice-card__icon" aria-hidden="true">
            <KeyRound size={21} strokeWidth={1.9} />
          </span>
          <div className="hh-choice-card__body">
            <strong className="hh-choice-card__title">Join a Flat</strong>
            <span className="hh-choice-card__desc">
              Enter an invitation code or use a shared link.
            </span>
          </div>
          <span className="hh-choice-card__cta">Join flat</span>
        </button>
      </div>

      <p className="hh-intro__note">
        <Home size={14} strokeWidth={1.8} aria-hidden="true" />
        <span>A household is separate from property listings. You can link a listing anytime.</span>
      </p>
    </div>
  );
}
