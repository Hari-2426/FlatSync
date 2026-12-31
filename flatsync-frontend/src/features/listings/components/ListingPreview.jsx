import { useState } from 'react';
import { AlertCircle, MapPin, Pencil } from 'lucide-react';
import {
  BHK_OPTIONS,
  findOptionLabel,
  formatINRCurrency,
  LISTING_FURNISHING_OPTIONS,
  LISTING_PREF_FIELDS,
  LISTING_TYPE_OPTIONS,
} from '../constants/listingOptions';
import { normalizeStepId } from '../constants/listingSteps';
import { getPricingBasisMeta } from '../utils/listingTitleGenerator';
import { ListingAuthImage } from './ListingAuthImage';
import { CostSummary } from './CostSummary';

/**
 * Clean, scannable preview of a listing.
 * - Inline editable title in wizard Review mode
 * - Hides empty optional sections
 * - Shows a compact validation summary containing ONLY missing required items
 * - Never exposes private address, phone, or email
 */
export function ListingPreview({
  draft,
  publisherFirstName,
  editable = false,
  onTitleChange,
  termsConfirmed = false,
  onToggleTerms,
  onEditStep,
}) {
  const images = draft?.images || [];
  const [selectedIdx, setSelectedIdx] = useState(0);
  const activeImage = images[selectedIdx] || images[0];

  const loc = draft?.location || {};
  const publicLoc = [loc.locality, loc.city, loc.state].filter(Boolean).join(', ');
  const basisMeta = getPricingBasisMeta(draft?.listingType, draft?.pricing?.pricingBasis);

  const selectedPrefs = LISTING_PREF_FIELDS.map((f) => {
    const val = draft?.preferences?.[f.key];
    if (!val || val === 'NO_PREFERENCE') return null;
    return { key: f.key, label: f.label, value: findOptionLabel(f.options, val) };
  }).filter(Boolean);

  const hasAmenities = Boolean(draft?.amenities?.length > 0);
  const hasHouseRules = Boolean(draft?.preferences?.houseRules?.trim());
  const hasDescription = Boolean(draft?.description?.trim());
  const isShared = draft?.listingType === 'PRIVATE_ROOM' || draft?.listingType === 'SHARED_ROOM';
  const vacancyUnit = draft?.listingType === 'SHARED_ROOM' ? 'bed' : 'room';

  const availabilityText = draft?.availableImmediately
    ? 'Available now'
    : draft?.availableFrom
    ? `Available from ${draft.availableFrom}`
    : '';

  // Compact missing-only validation summary
  const missingItems = [];
  const stepErrors = draft?.completion?.stepErrors || {};
  for (const [stepKey, list] of Object.entries(stepErrors)) {
    if (Array.isArray(list) && list.length > 0) {
      missingItems.push({ stepId: normalizeStepId(stepKey), message: list[0] });
    }
  }

  return (
    <div className="lsw-preview">
      {/* Compact validation alert ONLY when required fields are missing */}
      {editable && missingItems.length > 0 && (
        <div className="lsw-missing-box" role="alert">
          <div className="lsw-missing-box__head">
            <AlertCircle size={16} strokeWidth={2} aria-hidden="true" />
            <span>Complete these details before publishing:</span>
          </div>
          <ul className="lsw-missing-box__list">
            {missingItems.map((item) => (
              <li key={`${item.stepId}-${item.message}`}>
                <span>{item.message}</span>
                {onEditStep && (
                  <button
                    type="button"
                    className="lsw-link-btn"
                    onClick={() => onEditStep(item.stepId)}
                  >
                    Fix
                  </button>
                )}
              </li>
            ))}
          </ul>
        </div>
      )}

      {/* Gallery */}
      {images.length > 0 && (
        <div className="lsw-preview-gallery">
          <div className="lsw-preview-gallery__main">
            <ListingAuthImage src={activeImage?.url} alt={draft?.listingTitle || 'Property cover'} />
            {activeImage?.cover && <span className="ls-cover-badge">Cover</span>}
          </div>
          {images.length > 1 && (
            <div className="lsw-preview-gallery__thumbs">
              {images.slice(0, 6).map((img, i) => (
                <button
                  key={img.id}
                  type="button"
                  className={`lsw-preview-thumb ${i === selectedIdx ? 'is-active' : ''}`}
                  onClick={() => setSelectedIdx(i)}
                >
                  <ListingAuthImage src={img.url} alt={`Photo ${i + 1}`} />
                </button>
              ))}
            </div>
          )}
          {onEditStep && (
            <button
              type="button"
              className="lsw-preview-edit-float"
              onClick={() => onEditStep('photos')}
            >
              <Pencil size={12} /> Edit photos
            </button>
          )}
        </div>
      )}

      {/* Header: Editable Title + Price */}
      <div className="lsw-preview-row lsw-preview-head">
        <div style={{ flex: 1, minWidth: 0 }}>
          {editable && onTitleChange ? (
            <div className="pf-form-field" style={{ gap: 4 }}>
              <label htmlFor="lsw-review-title" className="lsw-label-xs">
                Listing title
              </label>
              <input
                id="lsw-review-title"
                type="text"
                maxLength={120}
                className="pf-input lsw-title-input"
                value={draft?.listingTitle || ''}
                placeholder="e.g. 2 BHK Flat in Gachibowli"
                onChange={(e) => onTitleChange(e.target.value)}
              />
            </div>
          ) : (
            <h2 className="lsw-preview-title">{draft?.listingTitle || 'Untitled listing'}</h2>
          )}
          {publicLoc && (
            <p className="lsw-preview-loc">
              <MapPin size={14} strokeWidth={1.9} /> {publicLoc}
            </p>
          )}
        </div>

        <div className="lsw-preview-price">
          <strong>{formatINRCurrency(draft?.pricing?.monthlyRent)}</strong>
          <span>{basisMeta.shortLabel}</span>
        </div>
      </div>

      {/* Space Details */}
      <div className="lsw-preview-section">
        <div className="lsw-preview-section__head">
          <h3>Space</h3>
          {onEditStep && (
            <button type="button" className="lsw-edit-btn" onClick={() => onEditStep('space')}>
              <Pencil size={13} /> Edit
            </button>
          )}
        </div>
        <div className="lsw-preview-chips">
          {draft?.listingType && (
            <span className="pf-chip">{findOptionLabel(LISTING_TYPE_OPTIONS, draft.listingType)}</span>
          )}
          {draft?.bhkConfiguration && (
            <span className="pf-chip">{findOptionLabel(BHK_OPTIONS, draft.bhkConfiguration)}</span>
          )}
          {draft?.furnishingStatus && (
            <span className="pf-chip">
              {findOptionLabel(LISTING_FURNISHING_OPTIONS, draft.furnishingStatus)}
            </span>
          )}
          {availabilityText && <span className="pf-chip">{availabilityText}</span>}
          {isShared && draft?.vacancies > 0 && (
            <span className="pf-chip">
              {draft.vacancies} {vacancyUnit}{draft.vacancies === 1 ? '' : 's'} available
            </span>
          )}
        </div>
        {hasDescription && <p className="lsw-preview-text">{draft.description}</p>}
      </div>

      {/* Cost Breakdown */}
      <div className="lsw-preview-section">
        <div className="lsw-preview-section__head">
          <h3>Location &amp; rent</h3>
          {onEditStep && (
            <button
              type="button"
              className="lsw-edit-btn"
              onClick={() => onEditStep('location-rent')}
            >
              <Pencil size={13} /> Edit
            </button>
          )}
        </div>
        <CostSummary pricing={draft?.pricing} detailed />
      </div>

      {/* Amenities (hidden if empty) */}
      {hasAmenities && (
        <div className="lsw-preview-section">
          <div className="lsw-preview-section__head">
            <h3>Amenities</h3>
            {onEditStep && (
              <button
                type="button"
                className="lsw-edit-btn"
                onClick={() => onEditStep('features')}
              >
                <Pencil size={13} /> Edit
              </button>
            )}
          </div>
          <div className="lsw-preview-chips">
            {draft.amenities.map((a) => (
              <span key={a.code} className="pf-chip">
                {a.displayName}
              </span>
            ))}
          </div>
        </div>
      )}

      {/* Living preferences & house rules (hidden if empty) */}
      {(selectedPrefs.length > 0 || hasHouseRules) && (
        <div className="lsw-preview-section">
          <div className="lsw-preview-section__head">
            <h3>Living preferences</h3>
            {onEditStep && (
              <button
                type="button"
                className="lsw-edit-btn"
                onClick={() => onEditStep('features')}
              >
                <Pencil size={13} /> Edit
              </button>
            )}
          </div>
          {selectedPrefs.length > 0 && (
            <dl className="lsw-suggest-list">
              {selectedPrefs.map((p) => (
                <div key={p.key} className="lsw-suggest-row">
                  <dt>{p.label}</dt>
                  <dd>{p.value}</dd>
                </div>
              ))}
            </dl>
          )}
          {hasHouseRules && (
            <p className="lsw-preview-text" style={{ marginTop: selectedPrefs.length ? 10 : 0 }}>
              {draft.preferences.houseRules}
            </p>
          )}
        </div>
      )}

      {/* Safe publisher metadata */}
      <div className="lsw-preview-section lsw-preview-byline">
        <span>Listed by <strong>{publisherFirstName || 'Property owner'}</strong></span>
        <span className="lsw-muted">Exact address &amp; contact details stay private.</span>
      </div>

      {/* Accuracy confirmation checkbox (wizard Review mode only) */}
      {editable && onToggleTerms && (
        <label className="lsw-terms-check">
          <input
            type="checkbox"
            checked={termsConfirmed}
            onChange={(e) => onToggleTerms(e.target.checked)}
          />
          <span>
            I confirm that the information is accurate and I have permission to list this property.
          </span>
        </label>
      )}
    </div>
  );
}
