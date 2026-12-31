import { BedDouble, Building2, Minus, Plus, Users } from 'lucide-react';
import {
  BHK_OPTIONS,
  LISTING_FURNISHING_OPTIONS,
  LISTING_TYPE_OPTIONS,
  PROPERTY_TYPE_OPTIONS,
} from '../constants/listingOptions';

function NumericStepper({ id, label, value, min = 0, max = 99, onChange, error }) {
  const numeric = value === '' || value === null || value === undefined ? '' : Number(value);
  const current = numeric === '' ? 0 : numeric;

  return (
    <div className="pf-form-field">
      <label htmlFor={id} className="pf-label">{label}</label>
      <div className={`ls-num-stepper ${error ? 'is-error' : ''}`}>
        <button
          type="button"
          className="ls-num-stepper__btn"
          aria-label={`Decrease ${label}`}
          disabled={current <= min}
          onClick={() => onChange(Math.max(min, current - 1))}
        >
          <Minus size={14} />
        </button>
        <input
          id={id}
          type="number"
          min={min}
          max={max}
          inputMode="numeric"
          className="ls-num-stepper__input"
          value={value ?? ''}
          onChange={(e) => {
            const raw = e.target.value;
            if (raw === '') onChange('');
            else {
              const parsed = Math.max(min, Math.min(max, Number(raw)));
              if (Number.isFinite(parsed)) onChange(parsed);
            }
          }}
        />
        <button
          type="button"
          className="ls-num-stepper__btn"
          aria-label={`Increase ${label}`}
          disabled={current >= max}
          onClick={() => onChange(Math.min(max, current + 1))}
        >
          <Plus size={14} />
        </button>
      </div>
      {error && <span className="pf-field-error">{error}</span>}
    </div>
  );
}

function getTypeIcon(val) {
  if (val === 'ENTIRE_FLAT') return <Building2 size={18} strokeWidth={1.85} />;
  if (val === 'PRIVATE_ROOM') return <BedDouble size={18} strokeWidth={1.85} />;
  return <Users size={18} strokeWidth={1.85} />;
}

export function PropertyDetailsStep({ data, errors = {}, onChange }) {
  const titleLen = (data.listingTitle || '').length;
  const descLen = (data.description || '').length;
  const todayStr = new Date().toISOString().split('T')[0];

  return (
    <div>
      <header className="ls-step-intro">
        <p className="ls-step-eyebrow">Step 1 of 7</p>
        <h2 className="ls-step-heading">Tell us about your property</h2>
        <p className="ls-step-desc">Start with the basic details of your available space.</p>
      </header>

      <div className="ls-section">
        <h3 className="ls-section__title">Listing type <span className="pf-label__req">*</span></h3>
        <div className="ls-grid-3">
          {LISTING_TYPE_OPTIONS.map((opt) => {
            const selected = data.listingType === opt.value;
            return (
              <button
                key={opt.value}
                type="button"
                aria-pressed={selected}
                className={`ls-type-card ${selected ? 'is-selected' : ''}`}
                onClick={() => onChange({ listingType: opt.value })}
              >
                <span className="ls-type-card__icon" aria-hidden="true">{getTypeIcon(opt.value)}</span>
                <span className="ls-type-card__title">{opt.label}</span>
                <span className="ls-type-card__desc">{opt.description}</span>
              </button>
            );
          })}
        </div>
        {errors.listingType && <span className="pf-field-error">{errors.listingType}</span>}
      </div>

      <div className="ls-section">
        <div className="ls-grid-2">
          <div className="pf-form-field">
            <label htmlFor="ls-property-type" className="pf-label">
              Property type <span className="pf-label__req">*</span>
            </label>
            <select
              id="ls-property-type"
              className={`pf-select ${errors.propertyType ? 'is-error' : ''}`}
              value={data.propertyType || ''}
              onChange={(e) => onChange({ propertyType: e.target.value || null })}
            >
              <option value="">Select property type</option>
              {PROPERTY_TYPE_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>{opt.label}</option>
              ))}
            </select>
            {errors.propertyType && <span className="pf-field-error">{errors.propertyType}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="ls-furnishing" className="pf-label">
              Furnishing status <span className="pf-label__req">*</span>
            </label>
            <select
              id="ls-furnishing"
              className={`pf-select ${errors.furnishingStatus ? 'is-error' : ''}`}
              value={data.furnishingStatus || ''}
              onChange={(e) => onChange({ furnishingStatus: e.target.value || null })}
            >
              <option value="">Select furnishing</option>
              {LISTING_FURNISHING_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>{opt.label}</option>
              ))}
            </select>
            {errors.furnishingStatus && <span className="pf-field-error">{errors.furnishingStatus}</span>}
          </div>

          <div className="pf-form-field ls-span-2">
            <label htmlFor="ls-title" className="pf-label">
              Listing title <span className="pf-label__req">*</span>
            </label>
            <input
              id="ls-title"
              type="text"
              maxLength={120}
              placeholder="e.g. Spacious 2 BHK flat near Gachibowli"
              className={`pf-input ${errors.listingTitle ? 'is-error' : ''}`}
              value={data.listingTitle || ''}
              onChange={(e) => onChange({ listingTitle: e.target.value })}
            />
            <div className="pf-field-hint">
              <span>{errors.listingTitle ? <span className="pf-field-error">{errors.listingTitle}</span> : 'Minimum 10 characters'}</span>
              <span>{titleLen}/120</span>
            </div>
          </div>
        </div>
      </div>

      <div className="ls-section">
        <h3 className="ls-section__title">Configuration &amp; counts</h3>
        <div className="pf-choice-group" role="group" aria-label="BHK configuration">
          {BHK_OPTIONS.map((opt) => (
            <button
              key={opt.value}
              type="button"
              aria-pressed={data.bhkConfiguration === opt.value}
              className={`pf-choice-btn ${data.bhkConfiguration === opt.value ? 'is-selected' : ''}`}
              onClick={() => onChange({ bhkConfiguration: opt.value })}
            >
              {opt.label}
            </button>
          ))}
        </div>

        <div className="ls-grid-3" style={{ marginTop: 6 }}>
          <NumericStepper id="ls-beds" label="Bedrooms" value={data.bedrooms} min={0} max={20} onChange={(v) => onChange({ bedrooms: v })} />
          <NumericStepper id="ls-baths" label="Bathrooms *" value={data.bathrooms} min={0} max={20} onChange={(v) => onChange({ bathrooms: v })} error={errors.bathrooms} />
          <NumericStepper id="ls-balc" label="Balconies" value={data.balconies} min={0} max={10} onChange={(v) => onChange({ balconies: v })} />
          <NumericStepper id="ls-floor" label="Floor number" value={data.floorNumber} min={0} max={150} onChange={(v) => onChange({ floorNumber: v })} error={errors.floorNumber} />
          <NumericStepper id="ls-total-floors" label="Total floors" value={data.totalFloors} min={0} max={150} onChange={(v) => onChange({ totalFloors: v })} />
          <NumericStepper id="ls-vacancies" label="Available vacancies *" value={data.vacancies} min={0} max={20} onChange={(v) => onChange({ vacancies: v })} error={errors.vacancies} />
        </div>

        <div className="ls-grid-2" style={{ marginTop: 6 }}>
          <div className="pf-form-field">
            <label htmlFor="ls-area" className="pf-label">Built-up area (sq ft) <span className="pf-label__opt">(Optional)</span></label>
            <input
              id="ls-area"
              type="number"
              min={0}
              inputMode="numeric"
              placeholder="e.g. 1250"
              className="pf-input"
              value={data.builtUpArea ?? ''}
              onChange={(e) => onChange({ builtUpArea: e.target.value === '' ? '' : Number(e.target.value) })}
            />
          </div>
          {data.listingType !== 'ENTIRE_FLAT' && (
            <NumericStepper id="ls-occ" label="Existing occupants" value={data.existingOccupants} min={0} max={20} onChange={(v) => onChange({ existingOccupants: v })} />
          )}
        </div>
      </div>

      <div className="ls-section">
        <h3 className="ls-section__title">Availability</h3>
        <div className="pf-choice-group">
          <button
            type="button"
            aria-pressed={Boolean(data.availableImmediately)}
            className={`pf-choice-btn ${data.availableImmediately ? 'is-selected' : ''}`}
            onClick={() => onChange({ availableImmediately: true, availableFrom: '' })}
          >
            Available immediately
          </button>
          <button
            type="button"
            aria-pressed={!data.availableImmediately}
            className={`pf-choice-btn ${!data.availableImmediately ? 'is-selected' : ''}`}
            onClick={() => onChange({ availableImmediately: false })}
          >
            Available from a specific date
          </button>
        </div>

        {!data.availableImmediately && (
          <div className="pf-form-field" style={{ maxWidth: 280 }}>
            <label htmlFor="ls-avail-date" className="pf-label">Available from</label>
            <input
              id="ls-avail-date"
              type="date"
              min={todayStr}
              className={`pf-input ${errors.availableFrom ? 'is-error' : ''}`}
              value={data.availableFrom || ''}
              onChange={(e) => onChange({ availableFrom: e.target.value })}
            />
            {errors.availableFrom && <span className="pf-field-error">{errors.availableFrom}</span>}
          </div>
        )}
      </div>

      <div className="ls-section">
        <label htmlFor="ls-description" className="pf-label">
          Property description <span className="pf-label__req">*</span>
        </label>
        <textarea
          id="ls-description"
          maxLength={2000}
          rows={5}
          placeholder="Describe natural light, kitchen setup, nearby transit, society vibe, and what makes this home great to live in."
          className={`pf-textarea ${errors.description ? 'is-error' : ''}`}
          value={data.description || ''}
          onChange={(e) => onChange({ description: e.target.value })}
        />
        <div className="pf-field-hint">
          <span>
            {errors.description ? (
              <span className="pf-field-error">{errors.description}</span>
            ) : (
              'Avoid sharing phone numbers, emails, or exact flat numbers in the description.'
            )}
          </span>
          <span>{descLen}/2000</span>
        </div>
      </div>
    </div>
  );
}
