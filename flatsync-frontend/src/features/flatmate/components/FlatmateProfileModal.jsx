import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { Ban, CheckCircle2, Flag, Home, MapPin, MessageSquare, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { ListingAuthImage } from '../../listings/components/ListingAuthImage';
import { formatINRShort, formatPricingBasis } from '../../discovery/utils/propertyFormatters';
import { conversationService } from '../../messaging/services/conversationService';
import { useHousehold } from '../../household/hooks/useHousehold';
import { groupCompatibilityService } from '../../groupcompatibility/services/groupCompatibilityService';
import { GroupCompatibilityModal } from '../../groupcompatibility/components/GroupCompatibilityModal';
import { flatmateService } from '../services/flatmateService';
import '../../groupcompatibility/styles/groupCompatibility.css';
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
import { SaveFlatmateButton } from './SaveFlatmateButton';
import { ConnectionButton } from './ConnectionButton';
import { CompatibilityBreakdown } from './CompatibilityBreakdown';
import { BlockUserModal } from './BlockUserModal';
import { ReportUserModal } from './ReportUserModal';

export function FlatmateProfileModal({
  profileId,
  onClose,
  onBlocked,
  onConnectionChange,
}) {
  const navigate = useNavigate();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [blockOpen, setBlockOpen] = useState(false);
  const [reportOpen, setReportOpen] = useState(false);
  const [groupCompat, setGroupCompat] = useState(null);
  const [groupCompatOpen, setGroupCompatOpen] = useState(false);
  const [groupCompatBusy, setGroupCompatBusy] = useState(false);
  const { isAdmin: isHouseholdAdmin, hasVacancy } = useHousehold();

  const isOpen = Boolean(profileId);
  useScrollLock(isOpen);

  useEffect(() => {
    if (!profileId) {
      setData(null);
      return undefined;
    }
    const controller = new AbortController();
    setLoading(true);
    setError('');

    flatmateService
      .getDetails(profileId, { signal: controller.signal })
      .then((res) => setData(res))
      .catch((err) => {
        if (err?.name !== 'AbortError') {
          setError(err?.message || 'This profile is currently unavailable.');
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });

    return () => controller.abort();
  }, [profileId]);

  useEffect(() => {
    if (!isOpen) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape' && !blockOpen && !reportOpen) onClose?.();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, blockOpen, reportOpen, onClose]);

  const lifestyleEntries = data?.lifestylePreferences ? Object.entries(data.lifestylePreferences) : [];
  const locationText = data ? [data.primaryLocality, data.city].filter(Boolean).join(', ') : '';

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-label="Flatmate profile details">
          <motion.div
            className="fm-modal-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
          />
          <motion.div
            className="fm-modal-card fm-modal-card--profile fm-modal-card--sheet-mobile"
            initial={{ opacity: 0, y: 18, scale: 0.985 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 12, scale: 0.985 }}
            transition={{ duration: 0.24, ease: [0.22, 1, 0.36, 1] }}
          >
            <header className="fm-modal-head">
              <span className="fm-intent-badge">{data ? formatIntentLabel(data.intent) : 'Profile'}</span>
              <div className="fm-modal-head__right">
                {data && <SaveFlatmateButton profileId={data.profileId} />}
                <button type="button" className="fs-icon-btn" aria-label="Close profile" onClick={onClose}>
                  <X size={19} />
                </button>
              </div>
            </header>

            <div className="fm-modal-body">
              {loading ? (
                <div className="fm-profile-loading">Loading profile…</div>
              ) : error || !data ? (
                <div className="fm-alert-error">{error || 'Profile not found.'}</div>
              ) : (
                <>
                  <div className="fm-detail-hero">
                    <FlatmateAvatar src={data.avatarUrl} name={data.displayName} size={78} />
                    <div className="fm-detail-hero__text">
                      <div className="fm-card__name-row">
                        <h2 className="fm-detail-name">{data.displayName}</h2>
                        {data.emailVerified && (
                          <span title="Email verified" aria-label="Email verified" className="fm-verified-icon">
                            <CheckCircle2 size={16} strokeWidth={2.2} />
                          </span>
                        )}
                      </div>
                      {data.occupation && <p className="fm-detail-occ">{formatOccupationLabel(data.occupation)}</p>}
                      {locationText && (
                        <p className="fm-detail-loc">
                          <MapPin size={14} /> {locationText}
                        </p>
                      )}
                    </div>
                  </div>

                  {data.bio && <p className="fm-detail-bio">{data.bio}</p>}

                  <div className="fm-detail-metrics">
                    <div>
                      <span>{data.intent === 'HAS_FLAT' ? 'Monthly rent' : 'Monthly budget'}</span>
                      <strong>{formatBudgetDisplay(data)}</strong>
                    </div>
                    <div>
                      <span>{data.intent === 'HAS_FLAT' ? 'Available' : 'Move-in'}</span>
                      <strong>{formatMoveInDisplay(data)}</strong>
                    </div>
                    {data.roomPreference && (
                      <div>
                        <span>Room preference</span>
                        <strong>{formatRoomPref(data.roomPreference)}</strong>
                      </div>
                    )}
                  </div>

                  {data.linkedListing && (
                    <section className="fm-sec">
                      <h3 className="fm-sec__label">Linked property</h3>
                      <div
                        className="fm-linked-flat"
                        role="link"
                        tabIndex={0}
                        onClick={() => {
                          onClose?.();
                          navigate(`/find-flat/${data.linkedListing.listingId}`);
                        }}
                      >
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
                        <span className="fm-linked-flat__cta">View flat</span>
                      </div>
                    </section>
                  )}

                  {lifestyleEntries.length > 0 && (
                    <section className="fm-sec">
                      <h3 className="fm-sec__label">Lifestyle preferences</h3>
                      <div className="fm-chip-row">
                        {lifestyleEntries.map(([k, v]) => (
                          <span key={k} className="fm-tag">
                            {LIFESTYLE_LABELS[k] || k}: {formatEnumLabel(v)}
                          </span>
                        ))}
                      </div>
                    </section>
                  )}

                  <CompatibilityBreakdown compatibility={data.compatibility} />

                  {isHouseholdAdmin && hasVacancy && (
                    <div style={{ marginTop: 12 }}>
                      <button
                        type="button"
                        className="hh-btn-secondary-sm"
                        disabled={groupCompatBusy}
                        onClick={async () => {
                          setGroupCompatBusy(true);
                          try {
                            const res = await groupCompatibilityService.getForFlatmate(data.profileId);
                            setGroupCompat(res);
                            setGroupCompatOpen(true);
                          } catch {
                            // Keep silent if ineligible
                          } finally {
                            setGroupCompatBusy(false);
                          }
                        }}
                      >
                        {groupCompatBusy ? 'Checking…' : 'Check household compatibility'}
                      </button>
                    </div>
                  )}

                  <div className="fm-safety-row">
                    <button type="button" className="fm-safety-btn" onClick={() => setReportOpen(true)}>
                      <Flag size={13} /> Report profile
                    </button>
                    <button type="button" className="fm-safety-btn fm-safety-btn--danger" onClick={() => setBlockOpen(true)}>
                      <Ban size={13} /> Block user
                    </button>
                  </div>
                </>
              )}
            </div>

            {data && (
              <footer className="fm-modal-foot fm-modal-foot--end">
                {data.connectionStatus === 'ACCEPTED' && (
                  <button
                    type="button"
                    className="fm-btn-primary-sm"
                    onClick={async () => {
                      try {
                        const conv = await conversationService.openFlatmate(data.profileId);
                        onClose?.();
                        navigate(`/messages/${conv.id}`);
                      } catch {}
                    }}
                  >
                    <MessageSquare size={15} strokeWidth={2} />
                    <span>Message</span>
                  </button>
                )}
                <ConnectionButton
                  profileId={data.profileId}
                  displayName={data.displayName}
                  status={data.connectionStatus}
                  requestId={data.connectionRequestId}
                  incomingRequest={data.incomingRequest}
                  onStatusChange={(next) => {
                    setData((prev) => (prev ? {
                      ...prev,
                      connectionStatus: next.status,
                      connectionRequestId: next.requestId,
                      incomingRequest: next.incomingRequest,
                    } : prev));
                    onConnectionChange?.(data.profileId, next);
                  }}
                />
              </footer>
            )}
          </motion.div>

          {data && (
            <>
              <BlockUserModal
                isOpen={blockOpen}
                profileId={data.profileId}
                displayName={data.displayName}
                onClose={() => setBlockOpen(false)}
                onBlocked={(pid) => {
                  onBlocked?.(pid);
                  onClose?.();
                }}
              />
              <ReportUserModal
                isOpen={reportOpen}
                profileId={data.profileId}
                displayName={data.displayName}
                onClose={() => setReportOpen(false)}
              />
              <GroupCompatibilityModal
                isOpen={groupCompatOpen}
                title={`Household match · ${data.displayName}`}
                compatibility={groupCompat}
                onClose={() => setGroupCompatOpen(false)}
              />
            </>
          )}
        </div>
      )}
    </AnimatePresence>
  );
}
