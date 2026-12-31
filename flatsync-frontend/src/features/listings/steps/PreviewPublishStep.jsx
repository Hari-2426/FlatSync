import { useState } from 'react';
import { CheckCircle2, MapPin, Pencil, XCircle } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import {
  BHK_OPTIONS,
  findOptionLabel,
  formatINRCurrency,
  LISTING_FURNISHING_OPTIONS,
  LISTING_PREF_FIELDS,
  LISTING_TYPE_OPTIONS,
  PRICING_BASIS_OPTIONS,
  PROPERTY_TYPE_OPTIONS,
} from '../constants/listingOptions';
import { stepEnumToId } from '../constants/listingSteps';
import { ListingAuthImage } from '../components/ListingAuthImage';
import { PricingSummary } from '../components/PricingSummary';
import '../styles/listingPreview.css';

export function PreviewPublishStep({
  draft,
  publisherFirstName,
  termsConfirmed,
  onToggleTerms,
  onEditStep,
}) {
  const images = draft?.images || [];
  const [selectedIdx, setSelectedIdx] = useState(0);
  const activeImage = images[selectedIdx] || images[0];
  const loc = draft?.location;
  const publicLoc = [loc?.locality, loc?.city, loc?.state].filter(Boolean).join(', ');
  const completion = draft?.completion;
  const checklist = completion?.checklist || [];
  const basisLabel = findOptionLabel(PRICING_BASIS_OPTIONS, draft?.pricing?.pricingBasis);

  return (
    <div>
      <header className="ls-step-intro">
        <p className="ls-step-eyebrow">Step 7 of 7</p>
        <h2 className="ls-step-heading">Review your listing</h2>
        <p className="ls-step-desc">
          Check how your property will appear before publishing. Your exact street address and contact details remain hidden.
        </p>
      </header>

      {/* Gallery */}
      {images.length > 0 && (
        <div className="lp-gallery">
          <div className="lp-gallery__main">
            <ListingAuthImage src={activeImage?.url} alt={draft?.listingTitle || 'Property cover'} />
            {activeImage?.cover && <span className="ls-cover-badge">Cover photo</span>}
          </div>
          {images.length > 1 && (
            <div className="lp-gallery__thumbs">
              {images.slice(0, 4).map((img, i) => (
                <button
                  key={img.id}
                  type="button"
                  className={`lp-gallery__thumb ${i === selectedIdx ? 'is-active' : ''}`}
                  onClick={() => setSelectedIdx(i)}
                >
                  <ListingAuthImage src={img.url} alt={`Thumbnail ${i + 1}`} />
                </button>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Summary header */}
      <div className="lp-section">
        <div className="lp-section__head">
          <div>
            <h3 style={{ fontSize: 20, fontWeight: 750, color: '#17191C' }}>
              {draft?.listingTitle || 'Untitled listing'}
            </h3>
            <p className="ls-summary__loc" style={{ marginTop: 4 }}>
              <MapPin size={14} /> {publicLoc || 'Location not added'}
            </p>
          </div>
          <div style={{ textAlign: 'right' }}>
            <p style={{ fontSize: 20, fontWeight: 750, color: '#17191C' }}>
              {formatINRCurrency(draft?.pricing?.monthlyRent)}
            </p>
            <p style={{ fontSize: 12, color: '#626870' }}>{basisLabel || 'per month'}</p>
          </div>
        </div>
      </div>

      {/* Property details */}
      <div className="lp-section">
        <div className="lp-section__head">
          <h4 className="lp-section__title">Property details</h4>
          <Button variant="secondary" size="sm" onClick={() => onEditStep('property')}>
            <Pencil size={13} /> Edit
          </Button>
        </div>
        <div className="pf-chip-list" style={{ marginBottom: 12 }}>
          {draft?.listingType && <span className="pf-chip">{findOptionLabel(LISTING_TYPE_OPTIONS, draft.listingType)}</span>}
          {draft?.propertyType && <span className="pf-chip">{findOptionLabel(PROPERTY_TYPE_OPTIONS, draft.propertyType)}</span>}
          {draft?.bhkConfiguration && <span className="pf-chip">{findOptionLabel(BHK_OPTIONS, draft.bhkConfiguration)}</span>}
          {draft?.furnishingStatus && <span className="pf-chip">{findOptionLabel(LISTING_FURNISHING_OPTIONS, draft.furnishingStatus)}</span>}
          {draft?.vacancies > 0 && <span className="pf-chip">{draft.vacancies} vacanc{draft.vacancies === 1 ? 'y' : 'ies'}</span>}
        </div>
        <p style={{ fontSize: 14, color: '#424850', lineHeight: 1.6 }}>
          {draft?.description || 'No description added yet.'}
        </p>
      </div>

      {/* Pricing */}
      <div className="lp-section">
        <div className="lp-section__head">
          <h4 className="lp-section__title">Rent &amp; charges</h4>
          <Button variant="secondary" size="sm" onClick={() => onEditStep('pricing')}>
            <Pencil size={13} /> Edit
          </Button>
        </div>
        <PricingSummary pricing={draft?.pricing} title="Published cost breakdown" />
      </div>

      {/* Amenities */}
      <div className="lp-section">
        <div className="lp-section__head">
          <h4 className="lp-section__title">Amenities</h4>
          <Button variant="secondary" size="sm" onClick={() => onEditStep('amenities')}>
            <Pencil size={13} /> Edit
          </Button>
        </div>
        {draft?.amenities?.length > 0 ? (
          <div className="pf-chip-list">
            {draft.amenities.map((a) => <span key={a.code} className="pf-chip">{a.displayName}</span>)}
          </div>
        ) : (
          <p className="pf-card__desc">No amenities selected.</p>
        )}
      </div>

      {/* Preferences */}
      <div className="lp-section">
        <div className="lp-section__head">
          <h4 className="lp-section__title">Flatmate preferences &amp; house rules</h4>
          <Button variant="secondary" size="sm" onClick={() => onEditStep('preferences')}>
            <Pencil size={13} /> Edit
          </Button>
        </div>
        <div className="pf-fields-grid">
          {LISTING_PREF_FIELDS.map((f) => {
            const val = draft?.preferences?.[f.key];
            if (!val) return null;
            return (
              <div key={f.key} className="pf-field">
                <p className="pf-field__label">{f.label}</p>
                <p className="pf-field__value">{findOptionLabel(f.options, val)}</p>
              </div>
            );
          })}
        </div>
        {draft?.preferences?.houseRules && (
          <p style={{ fontSize: 13.5, color: '#424850', marginTop: 12, lineHeight: 1.55 }}>
            {draft.preferences.houseRules}
          </p>
        )}
      </div>

      {/* Publisher info (safe public fields only) */}
      <div className="lp-section">
        <p className="pf-field__label">Listed by</p>
        <p className="pf-field__value">{publisherFirstName || 'Property owner'}</p>
        <p className="pf-card__desc" style={{ marginTop: 2 }}>
          Private phone number, email address, and exact street address are never exposed publicly.
        </p>
      </div>

      {/* Validation Checklist */}
      <div className="lp-section">
        <h4 className="lp-section__title" style={{ marginBottom: 12 }}>Publication checklist</h4>
        <div className="lp-checklist">
          {checklist.map((item) => (
            <div
              key={item.step}
              className={`lp-checklist__item ${item.complete ? 'is-complete' : item.required ? 'is-missing' : ''}`}
            >
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8, fontWeight: 600 }}>
                {item.complete ? <CheckCircle2 size={16} /> : item.required ? <XCircle size={16} /> : null}
                <span>{item.label}</span>
              </span>
              {!item.complete && (
                <button
                  type="button"
                  style={{ fontSize: 12.5, fontWeight: 700, textDecoration: 'underline', cursor: 'pointer' }}
                  onClick={() => onEditStep(stepEnumToId(item.step))}
                >
                  Fix
                </button>
              )}
            </div>
          ))}
        </div>
      </div>

      {/* Accuracy confirmation */}
      <div className="lp-section">
        <label style={{ display: 'flex', alignItems: 'flex-start', gap: 10, cursor: 'pointer', fontSize: 13.5, fontWeight: 600, color: '#17191C' }}>
          <input
            type="checkbox"
            checked={termsConfirmed}
            onChange={(e) => onToggleTerms(e.target.checked)}
            style={{ marginTop: 3 }}
          />
          <span>
            I confirm that the information provided is accurate and that I have permission to list this property.
          </span>
        </label>
      </div>
    </div>
  );
}
