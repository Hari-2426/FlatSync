import { MapPin } from 'lucide-react';
import {
  BHK_OPTIONS,
  findOptionLabel,
  formatINRCurrency,
  LISTING_TYPE_OPTIONS,
  PRICING_BASIS_OPTIONS,
} from '../constants/listingOptions';
import { ListingAuthImage } from './ListingAuthImage';
import { PricingSummary } from './PricingSummary';

export function ListingSummary({ property, location, pricing, images = [], completion }) {
  const cover = images.find((img) => img.cover) || images[0];
  const locText = [location?.locality, location?.city].filter(Boolean).join(', ');
  const basisLabel = findOptionLabel(PRICING_BASIS_OPTIONS, pricing?.pricingBasis) || 'per month';
  const pct = completion?.percentage ?? 0;

  return (
    <aside className="ls-summary-panel" aria-label="Live listing summary">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <span className="ls-summary__title">Live summary</span>
        <span style={{ fontSize: 12, fontWeight: 700, color: pct >= 80 ? '#216A4B' : '#C43D2C' }}>
          {pct}% ready
        </span>
      </div>

      <div className="ls-summary__thumb">
        <ListingAuthImage src={cover?.url} alt={property?.listingTitle || 'Listing preview'} />
      </div>

      <div>
        <h3 className="ls-summary__heading">
          {property?.listingTitle?.trim() || 'Untitled property listing'}
        </h3>
        {locText && (
          <p className="ls-summary__loc">
            <MapPin size={13} strokeWidth={1.9} />
            <span>{locText}</span>
          </p>
        )}
      </div>

      {Number(pricing?.monthlyRent) > 0 && (
        <p className="ls-summary__price">
          {formatINRCurrency(pricing.monthlyRent)}
          <span>{basisLabel}</span>
        </p>
      )}

      {(property?.listingType || property?.bhkConfiguration || property?.vacancies) && (
        <div className="pf-chip-list">
          {property.listingType && (
            <span className="pf-chip">{findOptionLabel(LISTING_TYPE_OPTIONS, property.listingType)}</span>
          )}
          {property.bhkConfiguration && (
            <span className="pf-chip">{findOptionLabel(BHK_OPTIONS, property.bhkConfiguration)}</span>
          )}
          {Number(property.vacancies) > 0 && (
            <span className="pf-chip">{property.vacancies} vacanc{Number(property.vacancies) === 1 ? 'y' : 'ies'}</span>
          )}
        </div>
      )}

      {Number(pricing?.monthlyRent) > 0 && (
        <PricingSummary pricing={pricing} title="Estimate" />
      )}
    </aside>
  );
}
