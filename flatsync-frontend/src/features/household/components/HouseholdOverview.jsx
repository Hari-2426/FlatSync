import { useNavigate } from 'react-router-dom';
import { Home } from 'lucide-react';
import { formatINRShort, formatPricingBasis } from '../../discovery/utils/propertyFormatters';
import { HouseholdMemberList } from './HouseholdMemberList';
import { HouseholdActivityFeed } from './HouseholdActivityFeed';

export function HouseholdOverview({
  household,
  isAdmin,
  pendingRequestsCount = 0,
  onOpenTab,
  onViewProfile,
  onRemoveMember,
}) {
  const navigate = useNavigate();

  return (
    <div className="hh-overview">
      {household.description && (
        <p className="hh-overview__desc">{household.description}</p>
      )}

      {isAdmin && pendingRequestsCount > 0 && (
        <div className="hh-attention-bar">
          <span>
            {pendingRequestsCount} pending join request{pendingRequestsCount === 1 ? '' : 's'} awaiting your review.
          </span>
          <button type="button" className="hh-btn-primary-sm" onClick={() => onOpenTab?.('requests')}>
            Review requests
          </button>
        </div>
      )}

      <div className="hh-overview__grid">
        <section className="hh-section">
          <div className="hh-section__head">
            <h2 className="hh-section__title">Members ({household.activeMembers})</h2>
            <button type="button" className="gc-link-btn" onClick={() => onOpenTab?.('members')}>
              View all
            </button>
          </div>
          <HouseholdMemberList
            members={household.members || []}
            isAdmin={isAdmin}
            onViewProfile={onViewProfile}
            onRemove={onRemoveMember}
          />
        </section>

        <div className="hh-overview__side">
          {household.linkedListing && (
            <section className="hh-section">
              <h2 className="hh-section__title">Linked listing</h2>
              <button
                type="button"
                className="hh-linked-card"
                onClick={() => navigate(`/find-flat/${household.linkedListing.listingId}`)}
              >
                <span className="hh-linked-card__icon" aria-hidden="true">
                  <Home size={18} strokeWidth={1.8} />
                </span>
                <div className="hh-linked-card__body">
                  <strong>{household.linkedListing.listingTitle}</strong>
                  <span>
                    {household.linkedListing.locality}, {household.linkedListing.city}
                    {household.linkedListing.monthlyRent != null && (
                      <> · {formatINRShort(household.linkedListing.monthlyRent)} {formatPricingBasis(household.linkedListing.pricingBasis)}</>
                    )}
                  </span>
                </div>
              </button>
            </section>
          )}

          <section className="hh-section">
            <div className="hh-section__head">
              <h2 className="hh-section__title">Shared expenses</h2>
              <button type="button" className="gc-link-btn" onClick={() => navigate('/expenses')}>
                Open expenses
              </button>
            </div>
            <p className="hh-muted">Split rent and groceries, track who owes whom, and settle up cleanly.</p>
          </section>

          <section className="hh-section">
            <div className="hh-section__head">
              <h2 className="hh-section__title">Tasks &amp; chores</h2>
              <button type="button" className="gc-link-btn" onClick={() => navigate('/tasks')}>
                Open tasks
              </button>
            </div>
            <p className="hh-muted">Track chores, automatic rotations, and upcoming responsibilities with your flatmates.</p>
          </section>

          <section className="hh-section">
            <div className="hh-section__head">
              <h2 className="hh-section__title">House rules</h2>
              <button type="button" className="gc-link-btn" onClick={() => onOpenTab?.('rules')}>
                {isAdmin ? 'Manage' : 'View all'}
              </button>
            </div>
            {(household.rules || []).length === 0 ? (
              <p className="hh-muted">No rules configured yet.</p>
            ) : (
              <div className="hh-chip-row">
                {household.rules.slice(0, 6).map((r) => (
                  <span key={r.id || r.ruleType} className="hh-rule-chip">
                    {r.ruleValue}
                  </span>
                ))}
              </div>
            )}
          </section>

          <section className="hh-section">
            <div className="hh-section__head">
              <h2 className="hh-section__title">Recent activity</h2>
              <button type="button" className="gc-link-btn" onClick={() => onOpenTab?.('activity')}>
                Full history
              </button>
            </div>
            <HouseholdActivityFeed householdId={household.id} limit={5} compact />
          </section>
        </div>
      </div>
    </div>
  );
}
