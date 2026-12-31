import { useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Home } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { Skeleton } from '../../../components/ui/Skeleton';
import { discoveryService } from '../services/discoveryService';
import { recentlyViewedService } from '../../dashboard/services/recentlyViewedService';
import { groupCompatibilityService } from '../../groupcompatibility/services/groupCompatibilityService';
import { GroupCompatibilityBadge } from '../../groupcompatibility/components/GroupCompatibilityBadge';
import { GroupCompatibilityModal } from '../../groupcompatibility/components/GroupCompatibilityModal';
import { householdService } from '../../household/services/householdService';
import { householdJoinRequestService } from '../../household/services/householdJoinRequestService';
import { useHousehold } from '../../household/hooks/useHousehold';
import { PropertyGallery } from '../components/PropertyGallery';
import { PropertyOverview } from '../components/PropertyOverview';
import { PropertyAmenities } from '../components/PropertyAmenities';
import { PropertyPreferences } from '../components/PropertyPreferences';
import { PropertyOwnerCard } from '../components/PropertyOwnerCard';
import { PropertyPricingCard } from '../components/PropertyPricingCard';
import '../styles/discovery.css';
import '../styles/propertyDetails.css';
import '../../groupcompatibility/styles/groupCompatibility.css';

export function FlatDetailsPage() {
  const { listingId } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const [property, setProperty] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState('');
  const [linkedHousehold, setLinkedHousehold] = useState(null);
  const [groupCompat, setGroupCompat] = useState(null);
  const [compatOpen, setCompatOpen] = useState(false);
  const [applyBusy, setApplyBusy] = useState(false);
  const [applyMessage, setApplyMessage] = useState('');
  const { household: myHousehold, refreshHousehold } = useHousehold();

  const backTarget = location.state?.fromSearch || '/find-flat';
  const recordedForIdRef = useRef(null);

  useEffect(() => {
    let cancelled = false;
    setIsLoading(true);
    setError('');
    window.scrollTo({ top: 0, behavior: 'auto' });

    discoveryService
      .getFlatDetails(listingId)
      .then((res) => {
        if (!cancelled) {
          setProperty(res);
          // Record view ONLY on successful eligible non-owned listing open (deduped against StrictMode)
          if (res?.listingId && !res.ownedByCurrentUser && recordedForIdRef.current !== res.listingId) {
            recordedForIdRef.current = res.listingId;
            recentlyViewedService.recordView(res.listingId).catch(() => {});
          }
          if (res?.listingId) {
            householdService.getSummaryByListing(res.listingId).then((hh) => {
              if (!cancelled) setLinkedHousehold(hh || null);
            }).catch(() => {});
            groupCompatibilityService.getForListing(res.listingId).then((gc) => {
              if (!cancelled) setGroupCompat(gc || null);
            }).catch(() => {});
          }
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err?.message || 'This property listing is no longer available.');
        }
      })
      .finally(() => {
        if (!cancelled) setIsLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [listingId]);

  if (isLoading) {
    return (
      <div className="pd-page" aria-busy="true">
        <Skeleton width="150px" height={20} />
        <Skeleton width="100%" height={360} radius="16px" />
        <div className="pd-layout">
          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            <Skeleton width="65%" height={30} />
            <Skeleton width="100%" height={120} radius="12px" />
          </div>
          <Skeleton width="100%" height={320} radius="16px" />
        </div>
      </div>
    );
  }

  if (error || !property) {
    return (
      <div className="pd-page">
        <button type="button" className="pd-back-btn" onClick={() => navigate(backTarget)}>
          <ArrowLeft size={16} />
          <span>Back to results</span>
        </button>

        <div className="fd-empty" role="alert">
          <div className="fd-empty__icon" aria-hidden="true">
            <Home size={26} strokeWidth={1.7} />
          </div>
          <h1 className="fd-empty__title">Listing unavailable</h1>
          <p className="fd-empty__desc">
            {error || 'This property may have been paused, occupied, or removed by the owner.'}
          </p>
          <div className="fd-empty__actions">
            <Button variant="primary" size="sm" onClick={() => navigate(backTarget)}>
              Back to results
            </Button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="pd-page">
      <button type="button" className="pd-back-btn" onClick={() => navigate(backTarget)}>
        <ArrowLeft size={16} />
        <span>Back to results</span>
      </button>

      <PropertyGallery
        listingId={property.listingId}
        images={property.images}
        title={property.listingTitle}
      />

      <div className="pd-layout">
        <div className="pd-main">
          <PropertyOverview property={property} />
          <PropertyAmenities amenities={property.amenities} />
          <PropertyPreferences preferences={property.preferences} />
          {linkedHousehold && groupCompat && (
            <section className="gc-listing-box" aria-label="Household compatibility">
              <div className="gc-listing-box__head">
                <h3 className="gc-listing-box__title">Household match · {linkedHousehold.name}</h3>
                <button type="button" className="gc-link-btn" onClick={() => setCompatOpen(true)}>
                  View compatibility
                </button>
              </div>
              <GroupCompatibilityBadge compatibility={groupCompat} compact />
              {linkedHousehold.allowListingApplications && !property.ownedByCurrentUser && !myHousehold && (
                <div>
                  <button
                    type="button"
                    className="hh-btn-primary-sm"
                    disabled={applyBusy || Boolean(applyMessage)}
                    onClick={async () => {
                      setApplyBusy(true);
                      try {
                        await householdJoinRequestService.submit({ listingId: property.listingId });
                        setApplyMessage('Join request sent to the household admin.');
                        refreshHousehold();
                      } catch (err) {
                        setApplyMessage(err?.message || 'Could not send request.');
                      } finally {
                        setApplyBusy(false);
                      }
                    }}
                  >
                    {applyMessage ? 'Request sent' : applyBusy ? 'Sending…' : 'Request to join'}
                  </button>
                  {applyMessage && <p className="hh-muted" style={{ marginTop: 6 }}>{applyMessage}</p>}
                </div>
              )}
            </section>
          )}
          <PropertyOwnerCard owner={property.listedBy} />
          <GroupCompatibilityModal
            isOpen={compatOpen}
            title={`Household match · ${linkedHousehold?.name || ''}`}
            compatibility={groupCompat}
            onClose={() => setCompatOpen(false)}
          />
        </div>

        <PropertyPricingCard
          listingId={property.listingId}
          pricing={property.pricing}
          title={property.listingTitle}
          property={property}
          ownedByCurrentUser={property.ownedByCurrentUser}
          onManageListing={() => navigate(`/listings/${property.listingId}/preview`)}
        />
      </div>
    </div>
  );
}
