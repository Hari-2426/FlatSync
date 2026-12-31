import { useState } from 'react';
import { Minus, Plus } from 'lucide-react';
import { AnimatePresence, motion } from 'framer-motion';
import {
  BHK_OPTIONS,
  LISTING_TYPE_OPTIONS,
  PROPERTY_TYPE_OPTIONS,
} from '../constants/listingOptions';
import { MOTION_EASE } from '../../../animations/motionConfig';
import { ListingTypeCard } from '../components/ListingTypeCard';
import { SelectionChip } from '../components/SelectionChip';
import { ExpandableSection } from '../components/ExpandableSection';

function CompactCounter({ id, label, value, min = 0, max = 50, onChange, error = '' }) {
  const numeric = value === '' || value === null || value === undefined ? min : Number(value);
  return (
    <div className="pf-form-field">
      <label htmlFor={id} className="pf-label">{label}</label>
      <div className={`ls-num-stepper ${error ? 'is-error' : ''}`}>
        <button
          type="button"
          className="ls-num-stepper__btn"
          aria-label={`Decrease ${label}`}
          disabled={numeric <= min}
          onClick={() => onChange(Math.max(min, numeric - 1))}
        >
          <Minus size={15} />
        </button>
        <input
          id={id}
          type="number"
          inputMode="numeric"
          min={min}
          max={max}
          className="ls-num-stepper__input"
          value={value === '' || value === null || value === undefined ? '' : value}
          onChange={(e) => {
            const raw = e.target.value;
            if (raw === '') onChange('');
            else onChange(Math.max(min, Math.min(max, Number(raw))));
          }}
        />
        <button
          type="button"
          className="ls-num-stepper__btn"
          aria-label={`Increase ${label}`}
          disabled={numeric >= max}
          onClick={() => onChange(Math.min(max, numeric + 1))}
        >
          <Plus size={15} />
        </button>
      </div>
      {error && <span className="pf-field-error">{error}</span>}
    </div>
  );
}

export function SpaceStep({ data = {}, errors = {}, onChange }) {
  const [moreOpen, setMoreOpen] = useState(
    Boolean(errors.bathrooms || errors.floorNumber || errors.description)
  );

  const todayISO = new Date().toISOString().split('T')[0];
  const isPrivateRoom = data.listingType === 'PRIVATE_ROOM';
  const isSharedRoom = data.listingType === 'SHARED_ROOM';
  const showVacancyCounter = isPrivateRoom || isSharedRoom;

  return (
    <div className="lsw-step">
      <h2 className="lsw-step__heading">What are you listing?</h2>

      {/* A. Listing Type */}
      <div className="lsw-group">
        <div className="lsw-type-grid" role="group" aria-label="Listing type">
          {LISTING_TYPE_OPTIONS.map((opt) => (
            <ListingTypeCard
              key={opt.value}
              value={opt.value}
              label={opt.label}
              selected={data.listingType === opt.value}
              onSelect={(val) => onChange({ listingType: val })}
            />
          ))}
        </div>
        {errors.listingType && <span className="pf-field-error">{errors.listingType}</span>}
      </div>

      {/* B. Flat Layout (BHK) */}
      <div className="lsw-group">
        <span className="lsw-label">Flat layout</span>
        <div className="lsw-chip-row" role="group" aria-label="Flat layout">
          {BHK_OPTIONS.map((opt) => (
            <SelectionChip
              key={opt.value}
              label={opt.label}
              selected={data.bhkConfiguration === opt.value}
              onClick={() =>
                onChange({
                  bhkConfiguration: opt.value,
                  ...(opt.value === 'BHK_5_PLUS' && (!data.bedrooms || Number(data.bedrooms) < 5)
                    ? { bedrooms: 5 }
                    : {}),
                })
              }
            />
          ))}
        </div>

        <AnimatePresence initial={false}>
          {data.bhkConfiguration === 'BHK_5_PLUS' && (
            <motion.div
              initial={{ height: 0, opacity: 0 }}
              animate={{ height: 'auto', opacity: 1 }}
              exit={{ height: 0, opacity: 0 }}
              transition={{ duration: 0.2, ease: MOTION_EASE }}
              style={{ overflow: 'hidden', maxWidth: 210, marginTop: 10 }}
            >
              <CompactCounter
                id="lsw-exact-bedrooms"
                label="Exact bedrooms"
                value={data.bedrooms || 5}
                min={5}
                max={20}
                onChange={(v) => onChange({ bedrooms: v })}
                error={errors.bedrooms}
              />
            </motion.div>
          )}
        </AnimatePresence>
      </div>

      {/* C. Furnishing + D. Availability side-by-side on desktop */}
      <div className="lsw-inline-pair">
        <div className="lsw-group">
          <span className="lsw-label">Furnishing</span>
          <div className="lsw-chip-row" role="group" aria-label="Furnishing status">
            {[
              { value: 'UNFURNISHED', label: 'Unfurnished' },
              { value: 'SEMI_FURNISHED', label: 'Semi-furnished' },
              { value: 'FULLY_FURNISHED', label: 'Fully furnished' },
            ].map((opt) => (
              <SelectionChip
                key={opt.value}
                label={opt.label}
                selected={data.furnishingStatus === opt.value}
                onClick={() => onChange({ furnishingStatus: opt.value })}
              />
            ))}
          </div>
          {errors.furnishingStatus && <span className="pf-field-error">{errors.furnishingStatus}</span>}
        </div>

        <div className="lsw-group">
          <span className="lsw-label">Availability</span>
          <div className="lsw-chip-row" role="group" aria-label="Availability">
            <SelectionChip
              label="Now"
              selected={Boolean(data.availableImmediately)}
              onClick={() => onChange({ availableImmediately: true, availableFrom: '' })}
            />
            <SelectionChip
              label="Pick a date"
              selected={!data.availableImmediately}
              onClick={() => onChange({ availableImmediately: false })}
            />
          </div>

          <AnimatePresence initial={false}>
            {!data.availableImmediately && (
              <motion.div
                initial={{ height: 0, opacity: 0 }}
                animate={{ height: 'auto', opacity: 1 }}
                exit={{ height: 0, opacity: 0 }}
                transition={{ duration: 0.2, ease: MOTION_EASE }}
                style={{ overflow: 'hidden', maxWidth: 220, marginTop: 10 }}
              >
                <input
                  id="lsw-available-from"
                  type="date"
                  min={todayISO}
                  aria-label="Available from date"
                  className={`pf-input ${errors.availableFrom ? 'is-error' : ''}`}
                  value={data.availableFrom || ''}
                  onChange={(e) => onChange({ availableFrom: e.target.value })}
                />
                {errors.availableFrom && (
                  <span className="pf-field-error" style={{ display: 'block', marginTop: 4 }}>
                    {errors.availableFrom}
                  </span>
                )}
              </motion.div>
            )}
          </AnimatePresence>
        </div>
      </div>

      {/* E. Dynamic Room / Bed Count (hidden for Entire Flat) */}
      <AnimatePresence initial={false}>
        {showVacancyCounter && (
          <motion.div
            key="vacancy"
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ duration: 0.2, ease: MOTION_EASE }}
            style={{ overflow: 'hidden', maxWidth: 220 }}
          >
            <CompactCounter
              id="lsw-vacancies"
              label={isSharedRoom ? 'Available beds' : 'Available rooms'}
              value={data.vacancies ?? 1}
              min={1}
              max={20}
              onChange={(v) => onChange({ vacancies: v })}
              error={errors.vacancies}
            />
          </motion.div>
        )}
      </AnimatePresence>

      {/* F. Collapsed More Property Details */}
      <ExpandableSection
        title="More property details"
        subtitle="Optional · property type, bathrooms, floor, area, description"
        isOpen={moreOpen}
        onToggle={setMoreOpen}
      >
        <div className="lsw-grid-2">
          <div className="pf-form-field">
            <label htmlFor="lsw-prop-type" className="pf-label">Property type</label>
            <select
              id="lsw-prop-type"
              className="pf-select"
              value={data.propertyType || ''}
              onChange={(e) => onChange({ propertyType: e.target.value })}
            >
              <option value="">Select type</option>
              {PROPERTY_TYPE_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>{o.label}</option>
              ))}
            </select>
          </div>

          <div className="pf-form-field">
            <label htmlFor="lsw-area" className="pf-label">Built-up area (sq. ft.)</label>
            <input
              id="lsw-area"
              type="number"
              inputMode="numeric"
              min={0}
              placeholder="e.g. 1250"
              className="pf-input"
              value={data.builtUpArea ?? ''}
              onChange={(e) => onChange({ builtUpArea: e.target.value })}
            />
          </div>

          <CompactCounter
            id="lsw-bathrooms"
            label="Bathrooms"
            value={data.bathrooms}
            min={0}
            max={20}
            onChange={(v) => onChange({ bathrooms: v })}
            error={errors.bathrooms}
          />

          <CompactCounter
            id="lsw-balconies"
            label="Balconies"
            value={data.balconies}
            min={0}
            max={15}
            onChange={(v) => onChange({ balconies: v })}
          />

          <CompactCounter
            id="lsw-floor"
            label="Floor number"
            value={data.floorNumber}
            min={0}
            max={120}
            onChange={(v) => onChange({ floorNumber: v })}
            error={errors.floorNumber}
          />

          <CompactCounter
            id="lsw-total-floors"
            label="Total floors"
            value={data.totalFloors}
            min={0}
            max={120}
            onChange={(v) => onChange({ totalFloors: v })}
          />

          {showVacancyCounter && (
            <CompactCounter
              id="lsw-occupants"
              label="Existing occupants"
              value={data.existingOccupants}
              min={0}
              max={20}
              onChange={(v) => onChange({ existingOccupants: v })}
            />
          )}

          <div className="pf-form-field ls-span-2">
            <label htmlFor="lsw-desc" className="pf-label">Property description</label>
            <textarea
              id="lsw-desc"
              rows={3}
              maxLength={2000}
              placeholder="Natural light, commute access, society vibe, or anything useful."
              className={`pf-textarea ${errors.description ? 'is-error' : ''}`}
              value={data.description || ''}
              onChange={(e) => onChange({ description: e.target.value })}
            />
            <div className="pf-field-hint">
              <span>Optional</span>
              <span>{(data.description || '').length}/2000</span>
            </div>
            {errors.description && <span className="pf-field-error">{errors.description}</span>}
          </div>
        </div>
      </ExpandableSection>
    </div>
  );
}
