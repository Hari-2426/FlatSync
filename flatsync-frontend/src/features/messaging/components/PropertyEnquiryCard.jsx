import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ChevronDown, Home } from 'lucide-react';
import { ListingAuthImage } from '../../listings/components/ListingAuthImage';
import { formatINRShort, formatPricingBasis } from '../../discovery/utils/propertyFormatters';

export function PropertyEnquiryCard({
  property,
  enquiryStatus,
  incomingPendingEnquiry = false,
  waitingForOwnerResponse = false,
  busy = false,
  onAccept,
  onDecline,
  onReport,
}) {
  const navigate = useNavigate();
  const [collapsed, setCollapsed] = useState(false);

  if (!property) return null;

  const locationText = [property.locality, property.city].filter(Boolean).join(', ');

  return (
    <div className="msg-prop-card">
      <div className="msg-prop-card__row">
        <div className="msg-prop-card__media">
          {property.coverImageUrl ? (
            <ListingAuthImage
              src={property.coverImageUrl}
              alt={property.title}
              className="msg-prop-card__img"
            />
          ) : (
            <Home size={18} strokeWidth={1.8} />
          )}
        </div>

        <div className="msg-prop-card__body">
          <div className="msg-prop-card__title-line">
            <strong className="msg-prop-card__title">{property.title}</strong>
            {!property.available && (
              <span className="msg-prop-pill is-unavail">Unavailable</span>
            )}
            {enquiryStatus === 'DECLINED' && (
              <span className="msg-prop-pill is-unavail">Declined</span>
            )}
          </div>
          {!collapsed && (
            <p className="msg-prop-card__meta">
              {locationText && <span>{locationText}</span>}
              {property.monthlyRent != null && (
                <span>
                  {locationText ? ' · ' : ''}
                  {formatINRShort(property.monthlyRent)} {formatPricingBasis(property.pricingBasis)}
                </span>
              )}
            </p>
          )}
        </div>

        <div className="msg-prop-card__actions">
          {property.available && (
            <button
              type="button"
              className="msg-prop-link"
              onClick={() => navigate(`/find-flat/${property.listingId}`)}
            >
              View property
            </button>
          )}
          <button
            type="button"
            className="msg-prop-toggle"
            aria-label={collapsed ? 'Expand property card' : 'Collapse property card'}
            onClick={() => setCollapsed((c) => !c)}
          >
            <ChevronDown
              size={15}
              style={{ transform: collapsed ? 'rotate(-90deg)' : 'rotate(0deg)', transition: 'transform 160ms ease' }}
            />
          </button>
        </div>
      </div>

      {incomingPendingEnquiry && (
        <div className="msg-enquiry-bar">
          <span className="msg-enquiry-bar__text">Someone is interested in your property.</span>
          <div className="msg-enquiry-bar__btns">
            <button type="button" className="fm-btn-primary-sm" disabled={busy} onClick={onAccept}>
              Accept
            </button>
            <button type="button" className="fm-btn-outline-sm" disabled={busy} onClick={onDecline}>
              Decline
            </button>
            <button type="button" className="fm-btn-outline-sm" disabled={busy} onClick={onReport}>
              Report
            </button>
          </div>
        </div>
      )}

      {waitingForOwnerResponse && (
        <div className="msg-enquiry-bar is-waiting">
          <span className="msg-enquiry-bar__text">Waiting for the property owner&apos;s response.</span>
        </div>
      )}
    </div>
  );
}
