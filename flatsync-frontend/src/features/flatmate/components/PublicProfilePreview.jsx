import { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { CheckCircle2, Eye, EyeOff, Home, Lock, MapPin, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { ListingAuthImage } from '../../listings/components/ListingAuthImage';
import { formatINRShort, formatPricingBasis } from '../../discovery/utils/propertyFormatters';
import { flatmateService } from '../services/flatmateService';
import {
  formatBudgetDisplay,
  formatEnumLabel,
  formatIntentLabel,
  formatMoveInDisplay,
  formatOccupationLabel,
  formatRoomPref,
  LIFESTYLE_LABELS,
} from '../utils/flatmateFormatters';
import { FlatmateAvatar } from './FlatmateAvatar';

/**
 * Read-only self-preview fetched from GET /api/v1/flatmates/me/preview.
 * Reuses the public-facing flatmate card & profile detail aesthetic with:
 * - NO compatibility percentage against self
 * - NO Save, Connect, Block, or Report buttons
 * - Explicit privacy label & indicator
 */
export function PublicProfilePreview({ isOpen, onClose, onEditVisibility }) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;
    const controller = new AbortController();
    setLoading(true);
    setError('');

    flatmateService
      .getMyPreview({ signal: controller.signal })
      .then((res) => setData(res))
      .catch((err) => {
        if (err?.name !== 'AbortError') {
          setError(err?.message || 'Unable to load your profile preview.');
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });

    return () => controller.abort();
  }, [isOpen]);

  useEffect(() => {
    if (!isOpen) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') onClose?.();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, onClose]);

  const locationText = data ? [data.primaryLocality, data.city].filter(Boolean).join(', ') : '';
  const lifestyleEntries = data?.lifestylePreferences ? Object.entries(data.lifestylePreferences) : [];
  const tags = Array.isArray(data?.lifestyleTags) ? data.lifestyleTags.slice(0, 3) : [];
  const isVisible = data?.visibility === 'VISIBLE';

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="fm-preview-title">
          <motion.div
            className="fm-modal-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2 }}
            onClick={onClose}
          />
          <motion.div
            className="fm-modal-card fm-modal-card--profile fm-modal-card--sheet-mobile"
            initial={{ opacity: 0, y: 16, scale: 0.985 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 10, scale: 0.985 }}
            transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
          >
            <header className="fm-modal-head">
              <div>
                <h2 id="fm-preview-title" className="fm-modal-title">Public profile preview</h2>
                <p className="fm-modal-sub">This is how your profile will appear to other flatmates.</p>
              </div>
              <button type="button" className="fs-icon-btn" aria-label="Close preview" onClick={onClose}>
                <X size={19} />
              </button>
            </header>

            <div className="fm-modal-body">
              {loading ? (
                <div className="fm-profile-loading">Loading your preview…</div>
              ) : error || !data ? (
                <div className="fm-alert-error" role="alert">{error || 'Preview unavailable.'}</div>
              ) : (
                <>
                  <div className={`fm-preview-status-strip ${isVisible ? 'is-visible' : ''}`}>
                    {isVisible ? <Eye size={14} strokeWidth={2.1} /> : <EyeOff size={14} strokeWidth={2.1} />}
                    <span>
                      {isVisible
                        ? 'Currently visible to eligible flatmates.'
                        : 'Currently hidden — only you can see this preview.'}
                    </span>
                  </div>

                  {/* Card preview */}
                  <section className="fm-sec">
                    <span className="fm-sec__label">Discovery card appearance</span>
                    <article className="fm-card fm-card--readonly" aria-label="Preview flatmate card">
                      <div className="fm-card__top">
                        <span className="fm-intent-badge">{formatIntentLabel(data.intent)}</span>
                      </div>

                      <div className="fm-card__identity">
                        <FlatmateAvatar src={data.avatarUrl} name={data.displayName} size={64} />
                        <div className="fm-card__id-text">
                          <div className="fm-card__name-row">
                            <h3 className="fm-card__name">{data.displayName || 'FlatSync Member'}</h3>
                            {data.emailVerified && (
                              <span title="Email verified" aria-label="Email verified" className="fm-verified-icon">
                                <CheckCircle2 size={14} strokeWidth={2.2} />
                              </span>
                            )}
                          </div>
                          {data.occupation && <p className="fm-card__occ">{formatOccupationLabel(data.occupation)}</p>}
                          <p className="fm-card__loc">
                            <MapPin size={13} strokeWidth={1.9} aria-hidden="true" />
                            <span>{locationText || 'Preferred city not set'}</span>
                          </p>
                        </div>
                      </div>

                      <div className="fm-card__metrics">
                        <div className="fm-card__metric">
                          <span className="fm-card__metric-label">
                            {data.intent === 'HAS_FLAT' ? 'Monthly rent' : 'Monthly budget'}
                          </span>
                          <strong className="fm-card__metric-val">{formatBudgetDisplay(data)}</strong>
                        </div>
                        <div className="fm-card__metric-divider" aria-hidden="true" />
                        <div className="fm-card__metric">
                          <span className="fm-card__metric-label">
                            {data.intent === 'HAS_FLAT' ? 'Available' : 'Move-in'}
                          </span>
                          <strong className="fm-card__metric-val">{formatMoveInDisplay(data)}</strong>
                        </div>
                      </div>

                      {tags.length > 0 && (
                        <div className="fm-card__tags">
                          {tags.map((tag) => (
                            <span key={tag} className="fm-tag">{tag}</span>
                          ))}
                        </div>
                      )}
                    </article>
                  </section>

                  {/* Full approved details preview */}
                  <section className="fm-sec">
                    <span className="fm-sec__label">Profile details view</span>
                    <div className="fm-preview-detail-box">
                      {data.bio ? (
                        <p className="fm-detail-bio">{data.bio}</p>
                      ) : (
                        <p className="fm-muted-note">No bio added yet.</p>
                      )}

                      {data.roomPreference && (
                        <p className="fm-preview-line">
                          <span>Room preference:</span> <strong>{formatRoomPref(data.roomPreference)}</strong>
                        </p>
                      )}

                      {data.linkedListing && (
                        <div className="fm-linked-flat fm-linked-flat--static">
                          <div className="fm-linked-flat__media">
                            {data.linkedListing.coverImageUrl ? (
                              <ListingAuthImage
                                src={data.linkedListing.coverImageUrl}
                                alt={data.linkedListing.listingTitle}
                                className="fm-linked-flat__img"
                              />
                            ) : (
                              <Home size={20} className="fm-linked-flat__icon" />
                            )}
                          </div>
                          <div className="fm-linked-flat__body">
                            <strong>{data.linkedListing.listingTitle}</strong>
                            <small>
                              {[data.linkedListing.locality, data.linkedListing.city].filter(Boolean).join(', ')} ·{' '}
                              {formatINRShort(data.linkedListing.monthlyRent)} {formatPricingBasis(data.linkedListing.pricingBasis)}
                            </small>
                          </div>
                        </div>
                      )}

                      {lifestyleEntries.length > 0 ? (
                        <div className="fm-chip-row">
                          {lifestyleEntries.map(([k, v]) => (
                            <span key={k} className="fm-tag">
                              {LIFESTYLE_LABELS[k] || k}: {formatEnumLabel(v)}
                            </span>
                          ))}
                        </div>
                      ) : (
                        <p className="fm-muted-note">No lifestyle preferences shared.</p>
                      )}
                    </div>
                  </section>

                  <p className="fm-privacy-note">
                    <Lock size={13} strokeWidth={2} aria-hidden="true" />
                    <span>Email address, mobile number, exact date of birth, and residential address are never shown.</span>
                  </p>
                </>
              )}
            </div>

            <footer className="fm-modal-foot fm-modal-foot--between">
              {onEditVisibility ? (
                <button
                  type="button"
                  className="fm-link-btn"
                  onClick={() => {
                    onClose?.();
                    onEditVisibility();
                  }}
                >
                  Edit visibility &amp; shared info
                </button>
              ) : <span />}
              <button type="button" className="fm-btn-primary-sm" onClick={onClose}>
                Done
              </button>
            </footer>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
