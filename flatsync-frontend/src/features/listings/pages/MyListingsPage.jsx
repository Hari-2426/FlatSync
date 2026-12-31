import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  CheckCircle2,
  Eye,
  MoreVertical,
  Pause,
  Pencil,
  Play,
  Plus,
  RefreshCw,
  Search,
  Trash2,
} from 'lucide-react';
import { motion } from 'framer-motion';
import { Button } from '../../../components/ui/Button';
import { EmptyState } from '../../../components/ui/EmptyState';
import { Skeleton } from '../../../components/ui/Skeleton';
import { ConfirmationModal } from '../../../components/modals/ConfirmationModal';
import { MOTION_SPRING } from '../../../animations/motionConfig';
import { listingService } from '../services/listingService';
import {
  BHK_OPTIONS,
  findOptionLabel,
  formatINRCurrency,
  LISTING_TYPE_OPTIONS,
  PRICING_BASIS_OPTIONS,
} from '../constants/listingOptions';
import { LISTING_STATUS_TABS } from '../constants/listingStatuses';
import { stepEnumToId, stepEnumToLabel } from '../constants/listingSteps';
import { ListingAuthImage } from '../components/ListingAuthImage';
import { ListingStatusBadge } from '../components/ListingStatusBadge';
import '../styles/myListings.css';
import '../../profile/styles/profileTabs.css';

export function MyListingsPage() {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState('ALL');
  const [search, setSearch] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [sortBy, setSortBy] = useState('updated');
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ items: [], totalPages: 0, statusCounts: {} });
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState('');
  const [openMenuId, setOpenMenuId] = useState(null);
  const [confirmState, setConfirmState] = useState(null);
  const [isActionBusy, setIsActionBusy] = useState(false);

  useEffect(() => {
    const t = setTimeout(() => {
      setDebouncedSearch(search);
      setPage(0);
    }, 320);
    return () => clearTimeout(t);
  }, [search]);

  useEffect(() => {
    const close = () => setOpenMenuId(null);
    document.addEventListener('click', close);
    return () => document.removeEventListener('click', close);
  }, []);

  const loadListings = useCallback(async () => {
    setIsLoading(true);
    setError('');
    try {
      const tabObj = LISTING_STATUS_TABS.find((t) => t.id === activeTab);
      const res = await listingService.getMyListings({
        status: tabObj?.queryStatus || null,
        search: debouncedSearch,
        sort: sortBy,
        page,
        size: 12,
      });
      setData(res);
    } catch (err) {
      setError(err.message || 'Could not load your listings.');
    } finally {
      setIsLoading(false);
    }
  }, [activeTab, debouncedSearch, sortBy, page]);

  useEffect(() => {
    loadListings();
  }, [loadListings]);

  const executeConfirm = async () => {
    if (!confirmState || isActionBusy) return;
    setIsActionBusy(true);
    try {
      if (confirmState.type === 'REMOVE') {
        await listingService.removeListing(confirmState.listingId);
      } else {
        await listingService.updateStatus(confirmState.listingId, confirmState.targetStatus);
      }
      setConfirmState(null);
      await loadListings();
    } catch (err) {
      setConfirmState((prev) => (prev ? { ...prev, error: err.message || 'Action failed.' } : null));
    } finally {
      setIsActionBusy(false);
    }
  };

  const counts = data.statusCounts || {};

  return (
    <div className="ml-page">
      <header className="ml-header">
        <div>
          <h1 className="pf-header__title">My Listings</h1>
          <p className="pf-header__subtitle">
            Create, manage and track your property listings.
          </p>
        </div>
        <Button variant="primary" onClick={() => navigate('/listings/new')}>
          <Plus size={16} strokeWidth={2.2} />
          <span>List a Flat</span>
        </Button>
      </header>

      {/* Category Tabs */}
      <div className="pf-tabs-wrap">
        <div className="pf-tabs" role="tablist" aria-label="Listing status filters">
          {LISTING_STATUS_TABS.map((tab) => {
            const active = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={active}
                className={`pf-tab ${active ? 'is-active' : ''}`}
                onClick={() => {
                  setActiveTab(tab.id);
                  setPage(0);
                }}
              >
                <span>{tab.label}</span>
                <span className="ml-tab-count">{counts[tab.id] ?? 0}</span>
                {active && (
                  <motion.span
                    layoutId="ml-active-tab-underline"
                    className="pf-tab__indicator"
                    transition={MOTION_SPRING}
                  />
                )}
              </button>
            );
          })}
        </div>
      </div>

      {/* Search & Sort Toolbar */}
      <div className="ml-toolbar">
        <div className="ml-search-wrap">
          <Search size={16} className="ml-search-icon" aria-hidden="true" />
          <input
            type="search"
            placeholder="Search by title, locality, or city…"
            className="ml-search-input"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>

        <select
          className="pf-select"
          style={{ width: 'auto', minHeight: 40, padding: '6px 12px' }}
          value={sortBy}
          onChange={(e) => {
            setSortBy(e.target.value);
            setPage(0);
          }}
          aria-label="Sort listings"
        >
          <option value="updated">Recently updated</option>
          <option value="newest">Newest created</option>
        </select>
      </div>

      {isLoading ? (
        <div className="ml-grid">
          <Skeleton width="100%" height={290} radius="16px" />
          <Skeleton width="100%" height={290} radius="16px" />
          <Skeleton width="100%" height={290} radius="16px" />
        </div>
      ) : error ? (
        <div className="pf-card" role="alert">
          <p className="pf-notice-banner pf-notice-banner--error">{error}</p>
          <Button variant="primary" size="sm" onClick={loadListings}>Retry</Button>
        </div>
      ) : data.items.length === 0 ? (
        <EmptyState
          title="No listings yet"
          description={
            activeTab === 'ALL' && !debouncedSearch
              ? 'Have a room or flat available? Create your first listing.'
              : 'No listings match this filter.'
          }
          action={
            <Button variant="primary" onClick={() => navigate('/listings/new')}>
              <Plus size={15} />
              <span>List a Flat</span>
            </Button>
          }
        />
      ) : (
        <div className="ml-grid">
          {data.items.map((item) => {
            const locText = [item.locality, item.city].filter(Boolean).join(', ');
            const isDraft = item.status === 'DRAFT';
            const editStep = stepEnumToId(item.lastVisitedStep);
            const menuOpen = openMenuId === item.listingId;

            return (
              <motion.article
                key={item.listingId}
                className="ml-card"
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ duration: 0.24 }}
              >
                <div className="ml-card__media">
                  <ListingAuthImage src={item.coverImageUrl} alt={item.listingTitle || 'Listing cover'} />
                  <div className="ml-card__badge">
                    <ListingStatusBadge status={item.status} />
                  </div>
                </div>

                <div className="ml-card__body">
                  <div className="ml-card__top">
                    <h3 className="ml-card__title">
                      {item.listingTitle || 'Untitled draft'}
                    </h3>
                    <div className="ml-menu-wrap" onClick={(e) => e.stopPropagation()}>
                      <button
                        type="button"
                        className="ls-photo-icon-btn"
                        aria-label="Listing actions"
                        onClick={() => setOpenMenuId(menuOpen ? null : item.listingId)}
                      >
                        <MoreVertical size={17} />
                      </button>

                      {menuOpen && (
                        <div className="ml-menu-panel" role="menu">
                          <button
                            type="button"
                            className="ml-menu-item"
                            onClick={() => navigate(`/listings/${item.listingId}/preview`)}
                          >
                            <Eye size={14} /> {isDraft ? 'Preview' : 'View listing'}
                          </button>

                          <button
                            type="button"
                            className="ml-menu-item"
                            onClick={() => navigate(`/listings/${item.listingId}/edit?step=${editStep}`)}
                          >
                            <Pencil size={14} /> {isDraft ? 'Continue editing' : 'Edit listing'}
                          </button>

                          {item.status === 'ACTIVE' && (
                            <button
                              type="button"
                              className="ml-menu-item"
                              onClick={() => {
                                setOpenMenuId(null);
                                setConfirmState({
                                  listingId: item.listingId,
                                  type: 'STATUS',
                                  targetStatus: 'PAUSED',
                                  title: 'Pause this listing?',
                                  description: 'Paused listings are temporarily hidden from discovery.',
                                  confirmLabel: 'Pause listing',
                                });
                              }}
                            >
                              <Pause size={14} /> Pause listing
                            </button>
                          )}

                          {(item.status === 'PAUSED' || item.status === 'OCCUPIED' || item.status === 'EXPIRED') && (
                            <button
                              type="button"
                              className="ml-menu-item"
                              onClick={() => {
                                setOpenMenuId(null);
                                setConfirmState({
                                  listingId: item.listingId,
                                  type: 'STATUS',
                                  targetStatus: 'ACTIVE',
                                  title:
                                    item.status === 'PAUSED'
                                      ? 'Reactivate listing?'
                                      : item.status === 'EXPIRED'
                                      ? 'Renew listing?'
                                      : 'Reopen listing?',
                                  description: 'This listing will become active for discovery again.',
                                  confirmLabel: 'Set Active',
                                });
                              }}
                            >
                              {item.status === 'EXPIRED' ? <RefreshCw size={14} /> : <Play size={14} />}
                              <span>
                                {item.status === 'PAUSED'
                                  ? 'Reactivate'
                                  : item.status === 'EXPIRED'
                                  ? 'Renew listing'
                                  : 'Reopen listing'}
                              </span>
                            </button>
                          )}

                          {(item.status === 'ACTIVE' || item.status === 'PAUSED') && (
                            <button
                              type="button"
                              className="ml-menu-item"
                              onClick={() => {
                                setOpenMenuId(null);
                                setConfirmState({
                                  listingId: item.listingId,
                                  type: 'STATUS',
                                  targetStatus: 'OCCUPIED',
                                  title: 'Mark as occupied?',
                                  description: 'We will hide this listing until a room opens up again.',
                                  confirmLabel: 'Mark occupied',
                                });
                              }}
                            >
                              <CheckCircle2 size={14} /> Mark as occupied
                            </button>
                          )}

                          <button
                            type="button"
                            className="ml-menu-item ml-menu-item--danger"
                            onClick={() => {
                              setOpenMenuId(null);
                              setConfirmState({
                                listingId: item.listingId,
                                type: 'REMOVE',
                                title: isDraft ? 'Delete this draft?' : 'Remove this listing?',
                                description: isDraft
                                  ? 'This draft will be removed from your listings.'
                                  : 'This listing will be permanently removed from discovery.',
                                confirmLabel: isDraft ? 'Delete draft' : 'Remove listing',
                              });
                            }}
                          >
                            <Trash2 size={14} /> {isDraft ? 'Delete draft' : 'Remove listing'}
                          </button>
                        </div>
                      )}
                    </div>
                  </div>

                  <div className="ml-card__meta">
                    {locText && <span>{locText}</span>}
                    {item.listingType && <span>{findOptionLabel(LISTING_TYPE_OPTIONS, item.listingType)}</span>}
                    {item.bhkConfiguration && <span>{findOptionLabel(BHK_OPTIONS, item.bhkConfiguration)}</span>}
                  </div>

                  {item.monthlyRent != null && (
                    <p className="ml-card__price">
                      {formatINRCurrency(item.monthlyRent)}{' '}
                      <span>{findOptionLabel(PRICING_BASIS_OPTIONS, item.pricingBasis) || '/ month'}</span>
                    </p>
                  )}

                  {isDraft && (
                    <div className="ml-card__progress">
                      <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                        <span>{item.completionPercentage}% complete</span>
                        <span>Last: {stepEnumToLabel(item.lastVisitedStep)}</span>
                      </div>
                      <div className="ml-card__track">
                        <div className="ml-card__fill" style={{ width: `${item.completionPercentage}%` }} />
                      </div>
                    </div>
                  )}

                  {item.hasPendingDraftEdits && !isDraft && (
                    <span className="pf-chip pf-chip--accent" style={{ alignSelf: 'flex-start', fontSize: 11.5 }}>
                      Unpublished draft edits
                    </span>
                  )}

                  <div className="ml-card__footer">
                    <span style={{ fontSize: 12, color: '#747B84' }}>
                      Updated {item.updatedAt ? new Date(item.updatedAt).toLocaleDateString('en-IN') : 'recently'}
                    </span>

                    {isDraft ? (
                      <Button
                        variant="primary"
                        size="sm"
                        onClick={() => navigate(`/listings/${item.listingId}/edit?step=${editStep}`)}
                      >
                        Continue
                      </Button>
                    ) : (
                      <Button
                        variant="secondary"
                        size="sm"
                        onClick={() => navigate(`/listings/${item.listingId}/preview`)}
                      >
                        View
                      </Button>
                    )}
                  </div>
                </div>
              </motion.article>
            );
          })}
        </div>
      )}

      {data.totalPages > 1 && (
        <div className="ml-pagination">
          <Button variant="secondary" size="sm" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>
            Previous
          </Button>
          <span style={{ fontSize: 13.5, fontWeight: 600, color: '#626870' }}>
            Page {page + 1} of {data.totalPages}
          </span>
          <Button
            variant="secondary"
            size="sm"
            disabled={page + 1 >= data.totalPages}
            onClick={() => setPage((p) => p + 1)}
          >
            Next
          </Button>
        </div>
      )}

      <ConfirmationModal
        isOpen={Boolean(confirmState)}
        title={confirmState?.title || ''}
        description={confirmState?.description || ''}
        errorMessage={confirmState?.error || ''}
        cancelLabel="Cancel"
        confirmLabel={confirmState?.confirmLabel || 'Confirm'}
        confirmLoading={isActionBusy}
        iconTone={confirmState?.type === 'REMOVE' ? 'danger' : 'warning'}
        onCancel={() => {
          if (!isActionBusy) setConfirmState(null);
        }}
        onConfirm={executeConfirm}
      />
    </div>
  );
}
