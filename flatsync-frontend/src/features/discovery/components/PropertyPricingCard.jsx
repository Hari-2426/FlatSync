import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { MessageSquare, Share2, Settings } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { SavePropertyButton } from '../../saved/components/SavePropertyButton';
import { formatINRShort, formatPricingBasis } from '../utils/propertyFormatters';
import { conversationService } from '../../messaging/services/conversationService';
import { useMessaging } from '../../messaging/context/MessagingContext';
import { buildPropertyEnquiryDraft } from '../../messaging/utils/messageUtils';

function formatChargeType(type, fixedAmount) {
  if (type === 'FIXED') return `${formatINRShort(fixedAmount)} / mo`;
  if (type === 'AS_PER_USAGE') return 'As per usage';
  return 'Included';
}

export function PropertyPricingCard({
  listingId,
  pricing,
  title,
  property,
  ownedByCurrentUser = false,
  onManageListing,
}) {
  const navigate = useNavigate();
  const { upsertConversation } = useMessaging();
  const [shareNote, setShareNote] = useState('');
  const [messagingBusy, setMessagingBusy] = useState(false);
  const [messageError, setMessageError] = useState('');

  if (!pricing) return null;

  const handleShare = async () => {
    const shareUrl = `${window.location.origin}/find-flat/${listingId}`;
    try {
      if (navigator.share) {
        await navigator.share({ title: title || 'FlatSync Listing', url: shareUrl });
        return;
      }
      await navigator.clipboard.writeText(shareUrl);
      setShareNote('Link copied!');
    } catch {
      setShareNote('Copy from address bar');
    } finally {
      setTimeout(() => setShareNote(''), 2500);
    }
  };

  return (
    <aside className="pd-pricing-card" aria-label="Rent and charges">
      <div className="pd-pricing-card__head">
        <strong>{formatINRShort(pricing.monthlyRent)}</strong>
        <span>/ month {formatPricingBasis(pricing.pricingBasis)}</span>
      </div>

      <div className="pd-pricing-rows">
        <div className="pd-pricing-row">
          <span>Monthly rent</span>
          <strong>{formatINRShort(pricing.monthlyRent)}</strong>
        </div>
        {Number(pricing.maintenanceCharges) > 0 && (
          <div className="pd-pricing-row">
            <span>Maintenance</span>
            <strong>{formatINRShort(pricing.maintenanceCharges)}</strong>
          </div>
        )}
        <div className="pd-pricing-row is-total">
          <span>Estimated monthly total</span>
          <strong>{formatINRShort(pricing.estimatedMonthlyCost)}</strong>
        </div>

        <div className="pd-pricing-sep" />

        <div className="pd-pricing-row">
          <span>Refundable deposit</span>
          <strong>{formatINRShort(pricing.securityDeposit)}</strong>
        </div>
        <div className="pd-pricing-row">
          <span>Brokerage</span>
          <strong>{formatINRShort(pricing.brokerageCharges)}</strong>
        </div>
        <div className="pd-pricing-row">
          <span>Other one-time charges</span>
          <strong>{formatINRShort(pricing.otherCharges)}</strong>
        </div>
        <div className="pd-pricing-row is-total">
          <span>Estimated move-in total</span>
          <strong>{formatINRShort(pricing.estimatedMoveInCost)}</strong>
        </div>
      </div>

      <div className="pd-terms-list">
        <div className="pd-term-item">
          <span>Electricity</span>
          <strong>{formatChargeType(pricing.electricityChargeType, pricing.electricityAmount)}</strong>
        </div>
        <div className="pd-term-item">
          <span>Water</span>
          <strong>{formatChargeType(pricing.waterChargeType, pricing.waterAmount)}</strong>
        </div>
        {pricing.minimumStayMonths > 0 && (
          <div className="pd-term-item">
            <span>Minimum stay</span>
            <strong>{pricing.minimumStayMonths} {pricing.minimumStayMonths === 1 ? 'month' : 'months'}</strong>
          </div>
        )}
        {pricing.noticePeriodDays > 0 && (
          <div className="pd-term-item">
            <span>Notice period</span>
            <strong>{pricing.noticePeriodDays} days</strong>
          </div>
        )}
        {pricing.negotiable && (
          <div className="pd-term-item">
            <span>Negotiable</span>
            <strong>Yes</strong>
          </div>
        )}
      </div>

      {pricing.hasUsageBasedCharges && (
        <p className="pd-pricing-note">
          Usage-based utility charges are excluded from fixed totals above.
        </p>
      )}

      <div className="pd-pricing-actions">
        {ownedByCurrentUser ? (
          <Button variant="primary" onClick={onManageListing}>
            <Settings size={16} />
            <span>Manage listing</span>
          </Button>
        ) : (
          <Button
            variant="primary"
            disabled={messagingBusy}
            onClick={async () => {
              setMessageError('');
              setMessagingBusy(true);
              try {
                const summary = await conversationService.openPropertyEnquiry(listingId);
                upsertConversation(summary);
                navigate(`/messages/${summary.id}`, {
                  state: {
                    prefillDraft: summary.lastMessageId
                      ? ''
                      : buildPropertyEnquiryDraft(property || { listingTitle: title }),
                  },
                });
              } catch (err) {
                setMessageError(err?.message || 'Unable to start enquiry right now.');
              } finally {
                setMessagingBusy(false);
              }
            }}
          >
            <MessageSquare size={16} />
            <span>{messagingBusy ? 'Opening…' : 'Message owner'}</span>
          </Button>
        )}

        {messageError && !ownedByCurrentUser && (
          <p className="pd-coming-soon-note" role="alert" style={{ color: '#B42318' }}>
            {messageError}
          </p>
        )}

        <div className="pd-pricing-subactions">
          <SavePropertyButton listingId={listingId} labelMode />
          <button type="button" className="pd-share-btn" onClick={handleShare}>
            <Share2 size={15} />
            <span>{shareNote || 'Share'}</span>
          </button>
        </div>
      </div>
    </aside>
  );
}
