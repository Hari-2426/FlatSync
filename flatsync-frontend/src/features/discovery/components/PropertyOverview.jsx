import { useState } from 'react';
import { MapPin } from 'lucide-react';
import {
  formatAvailability,
  formatBhk,
  formatFurnishing,
  formatListingType,
  formatPropertyType,
} from '../utils/propertyFormatters';

export function PropertyOverview({ property }) {
  const [expanded, setExpanded] = useState(false);

  const publicLoc = [property.locality, property.city, property.state].filter(Boolean).join(', ');
  const isShared = property.listingType === 'PRIVATE_ROOM' || property.listingType === 'SHARED_ROOM';
  const vacancyUnit = property.listingType === 'SHARED_ROOM' ? 'bed' : 'room';
  const publishedDate = property.publishedAt
    ? new Date(property.publishedAt).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })
    : '';

  const badges = [
    formatListingType(property.listingType),
    formatPropertyType(property.propertyType),
    formatBhk(property.bhkConfiguration),
    formatFurnishing(property.furnishingStatus),
    formatAvailability(property.availableImmediately, property.availableFrom),
    isShared && property.vacancies > 0
      ? `${property.vacancies} ${vacancyUnit}${property.vacancies === 1 ? '' : 's'} available`
      : '',
  ].filter(Boolean);

  const desc = (property.description || '').trim();
  const isLongDesc = desc.length > 260;

  // Clean property details grid — omit null/unavailable values and irrelevant fields
  const specRows = [
    property.bedrooms > 0 ? ['Bedrooms', String(property.bedrooms)] : null,
    property.bathrooms > 0 ? ['Bathrooms', String(property.bathrooms)] : null,
    property.balconies != null && property.balconies > 0 ? ['Balconies', String(property.balconies)] : null,
    property.floorNumber != null ? ['Floor', property.floorNumber === 0 ? 'Ground' : `${property.floorNumber}${property.totalFloors ? ` of ${property.totalFloors}` : ''}`] : null,
    property.builtUpArea > 0 ? ['Built-up area', `${property.builtUpArea.toLocaleString('en-IN')} sq. ft.`] : null,
    property.furnishingStatus ? ['Furnishing', formatFurnishing(property.furnishingStatus)] : null,
    isShared && property.vacancies > 0 ? ['Available vacancies', `${property.vacancies} ${vacancyUnit}${property.vacancies === 1 ? '' : 's'}`] : null,
    isShared && property.existingOccupants > 0 ? ['Current flatmates', String(property.existingOccupants)] : null,
  ].filter(Boolean);

  return (
    <>
      <section className="pd-overview">
        <h1 className="pd-title">{property.listingTitle || 'Untitled flat'}</h1>
        <div className="pd-overview__meta">
          {publicLoc && (
            <span className="pd-loc">
              <MapPin size={15} strokeWidth={1.9} aria-hidden="true" />
              {publicLoc}
            </span>
          )}
          {publishedDate && <span className="pd-pub-date">Listed {publishedDate}</span>}
        </div>

        <div className="pd-chips">
          {badges.map((b) => (
            <span key={b} className="pf-chip">{b}</span>
          ))}
        </div>
      </section>

      {desc && (
        <section className="pd-section">
          <h2 className="pd-section__title">About this place</h2>
          <p className="pd-desc">
            {isLongDesc && !expanded ? `${desc.slice(0, 260)}…` : desc}
          </p>
          {isLongDesc && (
            <button
              type="button"
              className="lsw-link-btn"
              style={{ marginTop: 8 }}
              onClick={() => setExpanded((v) => !v)}
            >
              {expanded ? 'Show less' : 'Read more'}
            </button>
          )}
        </section>
      )}

      {specRows.length > 0 && (
        <section className="pd-section">
          <h2 className="pd-section__title">Property details</h2>
          <dl className="pd-spec-grid">
            {specRows.map(([label, val]) => (
              <div key={label} className="pd-spec-item">
                <dt>{label}</dt>
                <dd>{val}</dd>
              </div>
            ))}
          </dl>
        </section>
      )}
    </>
  );
}
