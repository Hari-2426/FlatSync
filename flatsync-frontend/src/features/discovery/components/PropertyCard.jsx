import { useRef, useState } from 'react';
import {
  ArrowUpRight,
  BedDouble,
  Calendar,
  ChevronLeft,
  ChevronRight,
  Home,
  MapPin,
  Sofa,
} from 'lucide-react';
import { ListingAuthImage } from '../../listings/components/ListingAuthImage';
import { SavePropertyButton } from '../../saved/components/SavePropertyButton';
import {
  formatAvailability,
  formatBhk,
  formatFurnishing,
  formatINRShort,
  formatListingType,
  formatPricingBasis,
} from '../utils/propertyFormatters';
import '../styles/propertyCard.css';

export function PropertyCard({ property, onOpen }) {
  const images =
    Array.isArray(property.images) && property.images.length > 0
      ? property.images
      : property.coverImageUrl
      ? [{ id: 'cover', url: property.coverImageUrl }]
      : [];

  const [imgIdx, setImgIdx] = useState(0);
  const touchStartXRef = useRef(null);

  const safeIdx = images.length > 0 ? Math.min(imgIdx, images.length - 1) : 0;
  const activeUrl = images[safeIdx]?.url || null;

  const stepImage = (delta, e) => {
    e?.preventDefault();
    e?.stopPropagation();
    if (images.length <= 1) return;
    setImgIdx((prev) => (prev + delta + images.length) % images.length);
  };

  const handleTouchStart = (e) => {
    touchStartXRef.current = e.touches[0]?.clientX ?? null;
  };

  const handleTouchEnd = (e) => {
    if (touchStartXRef.current === null || images.length <= 1) return;
    const endX = e.changedTouches[0]?.clientX ?? touchStartXRef.current;
    const delta = endX - touchStartXRef.current;
    touchStartXRef.current = null;
    if (Math.abs(delta) > 40) {
      stepImage(delta < 0 ? 1 : -1);
    }
  };

  const locationText = [property.locality, property.city].filter(Boolean).join(', ');
  const bhkText = formatBhk(property.bhkConfiguration);
  const furnText = formatFurnishing(property.furnishingStatus);
  const availText = formatAvailability(property.availableImmediately, property.availableFrom);

  return (
    <article
      className="fd-card"
      role="link"
      tabIndex={0}
      onClick={() => onOpen?.(property.listingId)}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          onOpen?.(property.listingId);
        }
      }}
      aria-label={`${property.listingTitle || 'Property listing'} in ${locationText}`}
    >
      <div
        className="fd-card__media"
        onTouchStart={handleTouchStart}
        onTouchEnd={handleTouchEnd}
      >
        {activeUrl ? (
          <ListingAuthImage
            src={activeUrl}
            alt={property.listingTitle || 'Property photograph'}
            className="fd-card__img"
          />
        ) : (
          <div className="fd-card__placeholder" aria-hidden="true">
            <Home size={28} strokeWidth={1.5} />
          </div>
        )}

        {/* Top-left space badge */}
        <span className="fd-card__badge">{formatListingType(property.listingType)}</span>

        {/* Top-right save button */}
        <SavePropertyButton listingId={property.listingId} className="fd-card__heart" />

        {/* Manual prev/next controls on hover */}
        {images.length > 1 && (
          <>
            <button
              type="button"
              className="fd-card__nav fd-card__nav--prev"
              aria-label="Previous photo"
              onClick={(e) => stepImage(-1, e)}
            >
              <ChevronLeft size={16} />
            </button>
            <button
              type="button"
              className="fd-card__nav fd-card__nav--next"
              aria-label="Next photo"
              onClick={(e) => stepImage(1, e)}
            >
              <ChevronRight size={16} />
            </button>

            <div className="fd-card__dots" aria-hidden="true">
              {images.slice(0, 5).map((img, i) => (
                <span
                  key={img.id || i}
                  className={`fd-card__dot ${i === safeIdx ? 'is-active' : ''}`}
                />
              ))}
            </div>
          </>
        )}
      </div>

      <div className="fd-card__body">
        <div className="fd-card__title-row">
          <h3 className="fd-card__title">{property.listingTitle || 'Untitled flat'}</h3>
          <ArrowUpRight size={18} strokeWidth={2} className="fd-card__arrow" aria-hidden="true" />
        </div>

        {locationText && (
          <p className="fd-card__loc">
            <MapPin size={14} strokeWidth={1.8} aria-hidden="true" />
            <span>{locationText}</span>
          </p>
        )}

        <div className="fd-card__attrs">
          {bhkText && (
            <span className="fd-card__attr">
              <BedDouble size={14} strokeWidth={1.7} aria-hidden="true" />
              {bhkText}
            </span>
          )}
          {furnText && (
            <span className="fd-card__attr">
              <Sofa size={14} strokeWidth={1.7} aria-hidden="true" />
              {furnText}
            </span>
          )}
          {availText && (
            <span className="fd-card__attr">
              <Calendar size={14} strokeWidth={1.7} aria-hidden="true" />
              {availText}
            </span>
          )}
        </div>

        <div className="fd-card__footer">
          <div className="fd-card__price">
            <strong>{formatINRShort(property.monthlyRent)}</strong>
            <span> / month {formatPricingBasis(property.pricingBasis)}</span>
          </div>
          {property.brokerageFree && (
            <span className="fd-card__tag">No brokerage</span>
          )}
        </div>
      </div>
    </article>
  );
}
