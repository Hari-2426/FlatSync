import { useMemo, useState } from 'react';
import {
  Bookmark,
  CheckCircle2,
  Home,
  LayoutDashboard,
  PlusCircle,
  Search,
  Trash2,
  Users,
} from 'lucide-react';
import {
  defaultChecklist,
  sampleFlatmates,
  sampleFlats,
} from '../../data/sampleData';
import { useLocalStorage } from '../../hooks/useLocalStorage';
import { flatSyncApi } from '../../services/api';
import { Modal } from './Modal';
import { Button } from './Button';

function formatINR(value) {
  const num = Number(value);
  if (!Number.isFinite(num)) return '₹0';
  return `₹${Math.round(num).toLocaleString('en-IN')}`;
}

export function FlatSyncModals({ activeModal, onClose, onSwitchModal }) {
  // Saved state persisted in browser localStorage
  const [savedFlats, setSavedFlats] = useLocalStorage('flatsync_saved_flats', []);
  const [savedFlatmates, setSavedFlatmates] = useLocalStorage(
    'flatsync_saved_flatmates',
    []
  );
  const [drafts, setDrafts] = useLocalStorage('flatsync_listing_drafts', []);
  const [completedTasks, setCompletedTasks] = useLocalStorage(
    'flatsync_completed_tasks',
    []
  );

  // Local UI state
  const [flatQuery, setFlatQuery] = useState('');
  const [mateQuery, setMateQuery] = useState('');

  // List Your Flat form state
  const [locality, setLocality] = useState('');
  const [monthlyRent, setMonthlyRent] = useState('');
  const [amenities, setAmenities] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [draftSuccess, setDraftSuccess] = useState(false);

  // Manage My Flat expense splitter state
  const [expenseAmount, setExpenseAmount] = useState('2400');
  const [flatmateCount, setFlatmateCount] = useState('3');

  const filteredFlats = useMemo(() => {
    const q = flatQuery.trim().toLowerCase();
    if (!q) return sampleFlats;
    return sampleFlats.filter((flat) =>
      `${flat.locality} ${flat.configuration} ${flat.furnishing} ${flat.amenities}`
        .toLowerCase()
        .includes(q)
    );
  }, [flatQuery]);

  const filteredFlatmates = useMemo(() => {
    const q = mateQuery.trim().toLowerCase();
    if (!q) return sampleFlatmates;
    return sampleFlatmates.filter((mate) =>
      `${mate.name} ${mate.locality} ${mate.bio} ${mate.traits.join(' ')}`
        .toLowerCase()
        .includes(q)
    );
  }, [mateQuery]);

  const toggleSavedFlat = (id) => {
    setSavedFlats((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const toggleSavedMate = (id) => {
    setSavedFlatmates((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const toggleTask = (id) => {
    setCompletedTasks((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const handleDraftSubmit = async (event) => {
    event.preventDefault();
    setDraftSuccess(false);

    const errors = {};
    if (!locality.trim()) {
      errors.locality = 'Please enter a locality or neighbourhood.';
    }
    const rentNum = Number(monthlyRent);
    if (!monthlyRent.trim() || !Number.isFinite(rentNum) || rentNum <= 0) {
      errors.monthlyRent = 'Please enter a valid monthly rent.';
    }
    if (amenities.trim().length < 5) {
      errors.amenities = 'Please add brief room and amenity details.';
    }

    if (Object.keys(errors).length > 0) {
      setFormErrors(errors);
      return;
    }

    setFormErrors({});
    const saved = await flatSyncApi.saveListingDraft({
      locality: locality.trim(),
      monthlyRent: rentNum,
      amenities: amenities.trim(),
    });

    setDrafts((prev) => [saved, ...prev]);
    setLocality('');
    setMonthlyRent('');
    setAmenities('');
    setDraftSuccess(true);
  };

  const removeDraft = (id) => {
    setDrafts((prev) => prev.filter((draft) => draft.id !== id));
  };

  const parsedExpense = Math.max(0, Number(expenseAmount) || 0);
  const parsedPeople = Math.max(1, Math.floor(Number(flatmateCount) || 1));
  const perPersonShare = parsedExpense / parsedPeople;

  return (
    <>
      {/* FIND A FLAT MODAL */}
      <Modal
        isOpen={activeModal === 'flats'}
        title="Find a flat"
        subtitle="Sample homes in Hyderabad · Saved flats stay in your browser"
        onClose={onClose}
        maxWidth={720}
      >
        <div className="fs-search">
          <Search size={17} className="fs-search__icon" />
          <input
            type="search"
            className="fs-input"
            placeholder="Search by locality, BHK, or amenity (e.g. Madhapur, balcony)…"
            value={flatQuery}
            onChange={(e) => setFlatQuery(e.target.value)}
            aria-label="Search sample flats"
          />
        </div>

        {filteredFlats.length === 0 ? (
          <p className="fs-empty">No sample flats match &ldquo;{flatQuery}&rdquo;.</p>
        ) : (
          <div className="fs-card-list">
            {filteredFlats.map((flat) => {
              const isSaved = savedFlats.includes(flat.id);
              return (
                <article key={flat.id} className="fs-flat-card">
                  <img
                    src={flat.image}
                    alt={`${flat.locality} ${flat.configuration}`}
                    className="fs-flat-card__img"
                    loading="lazy"
                  />
                  <div className="fs-flat-card__content">
                    <div className="fs-flat-card__top">
                      <div>
                        <h3 className="fs-flat-card__title">{flat.locality}</h3>
                        <p className="fs-flat-card__price">
                          {formatINR(flat.rent)}/month
                        </p>
                      </div>
                      <button
                        type="button"
                        className={`fs-save-btn ${isSaved ? 'is-saved' : ''}`}
                        onClick={() => toggleSavedFlat(flat.id)}
                        aria-pressed={isSaved}
                      >
                        <Bookmark
                          size={14}
                          fill={isSaved ? 'currentColor' : 'none'}
                        />
                        <span>{isSaved ? 'Saved' : 'Save'}</span>
                      </button>
                    </div>
                    <p className="fs-flat-card__meta">
                      {flat.furnishing} · {flat.configuration}
                    </p>
                    <p className="fs-flat-card__desc">{flat.amenities}</p>
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </Modal>

      {/* FIND A FLATMATE MODAL */}
      <Modal
        isOpen={activeModal === 'flatmates'}
        title="Find a flatmate"
        subtitle="Compare routines, budgets and habits before you move in"
        onClose={onClose}
        maxWidth={680}
      >
        <div className="fs-search">
          <Search size={17} className="fs-search__icon" />
          <input
            type="search"
            className="fs-input"
            placeholder="Search by name, locality, or habit (e.g. Kondapur, early riser)…"
            value={mateQuery}
            onChange={(e) => setMateQuery(e.target.value)}
            aria-label="Search flatmate profiles"
          />
        </div>

        {filteredFlatmates.length === 0 ? (
          <p className="fs-empty">No profiles match &ldquo;{mateQuery}&rdquo;.</p>
        ) : (
          <div className="fs-card-list">
            {filteredFlatmates.map((mate) => {
              const isSaved = savedFlatmates.includes(mate.id);
              return (
                <article key={mate.id} className="fs-mate-card">
                  <div className="fs-mate-card__lead">
                    <div className="fs-mate-avatar" aria-hidden="true">
                      {mate.name[0]}
                    </div>
                    <div>
                      <h3 className="fs-flat-card__title">{mate.name}</h3>
                      <p className="fs-flat-card__price">
                        {mate.locality} · {formatINR(mate.budget)}
                      </p>
                      <p className="fs-flat-card__desc">{mate.bio}</p>
                      <div className="fs-tags">
                        {mate.traits.map((trait) => (
                          <span key={trait} className="fs-tag">
                            {trait}
                          </span>
                        ))}
                      </div>
                    </div>
                  </div>
                  <button
                    type="button"
                    className={`fs-save-btn ${isSaved ? 'is-saved' : ''}`}
                    onClick={() => toggleSavedMate(mate.id)}
                    aria-pressed={isSaved}
                  >
                    <Bookmark
                      size={14}
                      fill={isSaved ? 'currentColor' : 'none'}
                    />
                    <span>{isSaved ? 'Saved' : 'Save'}</span>
                  </button>
                </article>
              );
            })}
          </div>
        )}
      </Modal>

      {/* LIST YOUR FLAT MODAL */}
      <Modal
        isOpen={activeModal === 'list-flat'}
        title="List your flat"
        subtitle="Save a draft for your spare room locally in this browser"
        onClose={() => {
          setDraftSuccess(false);
          onClose();
        }}
        maxWidth={600}
      >
        {draftSuccess && (
          <div className="fs-success-banner" role="status">
            <CheckCircle2 size={18} />
            <span>Draft saved in your browser. No listing is published.</span>
          </div>
        )}

        <form onSubmit={handleDraftSubmit} noValidate>
          <div className="fs-field">
            <label htmlFor="draft-locality" className="fs-label">
              Locality
            </label>
            <input
              id="draft-locality"
              type="text"
              className="fs-input"
              placeholder="e.g. Madhapur, Hyderabad"
              value={locality}
              onChange={(e) => setLocality(e.target.value)}
            />
            {formErrors.locality && (
              <span className="fs-error">{formErrors.locality}</span>
            )}
          </div>

          <div className="fs-field">
            <label htmlFor="draft-rent" className="fs-label">
              Monthly rent (₹)
            </label>
            <input
              id="draft-rent"
              type="number"
              min="1"
              className="fs-input"
              placeholder="e.g. 14000"
              value={monthlyRent}
              onChange={(e) => setMonthlyRent(e.target.value)}
            />
            {formErrors.monthlyRent && (
              <span className="fs-error">{formErrors.monthlyRent}</span>
            )}
          </div>

          <div className="fs-field">
            <label htmlFor="draft-amenities" className="fs-label">
              Room and amenities
            </label>
            <textarea
              id="draft-amenities"
              className="fs-textarea"
              placeholder="e.g. Furnished private room in 2 BHK, balcony, Wi-Fi and open kitchen."
              value={amenities}
              onChange={(e) => setAmenities(e.target.value)}
            />
            {formErrors.amenities && (
              <span className="fs-error">{formErrors.amenities}</span>
            )}
          </div>

          <div className="fs-modal-footer-actions">
            <Button variant="outline" onClick={onClose}>
              Cancel
            </Button>
            <Button type="submit" variant="brown">
              Save draft
            </Button>
          </div>
        </form>

        {drafts.length > 0 && (
          <div className="fs-drafts">
            <h3 className="fs-panel__heading">Saved drafts ({drafts.length})</h3>
            {drafts.map((draft) => (
              <div key={draft.id} className="fs-draft-item">
                <div>
                  <p className="fs-flat-card__title">{draft.locality}</p>
                  <p className="fs-flat-card__price">
                    {formatINR(draft.monthlyRent)}/month
                  </p>
                  <p className="fs-flat-card__desc">{draft.amenities}</p>
                </div>
                <button
                  type="button"
                  className="fs-save-btn"
                  onClick={() => removeDraft(draft.id)}
                  aria-label={`Delete draft for ${draft.locality}`}
                >
                  <Trash2 size={14} />
                </button>
              </div>
            ))}
          </div>
        )}
      </Modal>

      {/* MANAGE MY FLAT DEMO MODAL */}
      <Modal
        isOpen={activeModal === 'manage'}
        title="Manage my flat"
        subtitle="Try the interactive expense splitter and shared household checklist"
        onClose={onClose}
        maxWidth={740}
      >
        <div className="fs-manage-grid">
          <div className="fs-panel">
            <h3 className="fs-panel__heading">Expense splitter</h3>
            <div className="fs-field">
              <label htmlFor="expense-total" className="fs-label">
                Expense (₹)
              </label>
              <input
                id="expense-total"
                type="number"
                min="0"
                className="fs-input"
                value={expenseAmount}
                onChange={(e) => setExpenseAmount(e.target.value)}
              />
            </div>

            <div className="fs-field">
              <label htmlFor="flatmate-count" className="fs-label">
                Flatmates including yourself
              </label>
              <input
                id="flatmate-count"
                type="number"
                min="1"
                max="20"
                className="fs-input"
                value={flatmateCount}
                onChange={(e) => setFlatmateCount(e.target.value)}
              />
            </div>

            <div className="fs-split-result" aria-live="polite">
              <span className="fs-split-result__label">Per person</span>
              <span className="fs-split-result__value">
                {formatINR(perPersonShare)}
              </span>
            </div>
          </div>

          <div className="fs-panel">
            <h3 className="fs-panel__heading">Household checklist</h3>
            <p className="fs-note">
              Tick off completed chores — progress stays saved in your browser.
            </p>
            <div className="fs-checklist">
              {defaultChecklist.map((task) => {
                const isDone = completedTasks.includes(task.id);
                return (
                  <label
                    key={task.id}
                    className={`fs-check-item ${isDone ? 'is-done' : ''}`}
                  >
                    <input
                      type="checkbox"
                      checked={isDone}
                      onChange={() => toggleTask(task.id)}
                    />
                    <span>{task.label}</span>
                  </label>
                );
              })}
            </div>
          </div>
        </div>
      </Modal>

      {/* GET STARTED MODAL */}
      <Modal
        isOpen={activeModal === 'get-started'}
        title="Get started with FlatSync"
        subtitle="Choose where you'd like to begin"
        onClose={onClose}
        maxWidth={640}
      >
        <div className="fs-journey-grid">
          <button
            type="button"
            className="fs-journey-tile"
            onClick={() => onSwitchModal('flats')}
          >
            <span className="fs-journey-tile__icon">
              <Home size={19} />
            </span>
            <span className="fs-journey-tile__title">Find a Flat</span>
            <span className="fs-journey-tile__desc">
              Explore furnished and semi-furnished homes across Hyderabad.
            </span>
          </button>

          <button
            type="button"
            className="fs-journey-tile"
            onClick={() => onSwitchModal('flatmates')}
          >
            <span className="fs-journey-tile__icon">
              <Users size={19} />
            </span>
            <span className="fs-journey-tile__title">Find a Flatmate</span>
            <span className="fs-journey-tile__desc">
              Compare routines, budgets and lifestyle preferences.
            </span>
          </button>

          <button
            type="button"
            className="fs-journey-tile"
            onClick={() => onSwitchModal('list-flat')}
          >
            <span className="fs-journey-tile__icon">
              <PlusCircle size={19} />
            </span>
            <span className="fs-journey-tile__title">List Your Flat</span>
            <span className="fs-journey-tile__desc">
              Draft a listing for your spare room in a few seconds.
            </span>
          </button>

          <button
            type="button"
            className="fs-journey-tile"
            onClick={() => onSwitchModal('manage')}
          >
            <span className="fs-journey-tile__icon">
              <LayoutDashboard size={19} />
            </span>
            <span className="fs-journey-tile__title">Manage My Flat</span>
            <span className="fs-journey-tile__desc">
              Split shared bills equally and manage household chores.
            </span>
          </button>
        </div>
      </Modal>
    </>
  );
}
