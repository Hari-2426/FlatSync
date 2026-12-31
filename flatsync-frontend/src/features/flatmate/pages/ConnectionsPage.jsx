import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Search, Users } from 'lucide-react';
import { connectionService } from '../services/connectionService';
import { useFlatmateContext } from '../context/FlatmateContext';
import { FlatmateTabs } from '../components/FlatmateTabs';
import { ConnectionRequestCard } from '../components/ConnectionRequestCard';
import { FlatmateProfileModal } from '../components/FlatmateProfileModal';
import { FlatmateEmptyState } from '../components/FlatmateEmptyState';
import '../styles/flatmate.css';
import '../styles/flatmateFilters.css';
import '../styles/flatmateCard.css';
import '../styles/flatmateProfile.css';
import '../styles/connections.css';

export function ConnectionsPage() {
  const navigate = useNavigate();
  const { showToast } = useFlatmateContext();
  const [items, setItems] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [activeProfileId, setActiveProfileId] = useState(null);
  const [removeTarget, setRemoveTarget] = useState(null);
  const [removing, setRemoving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await connectionService.listConnections({ search, page: 0, size: 24 });
      setItems(res?.items || []);
    } catch {
      setItems([]);
    } finally {
      setLoading(false);
    }
  }, [search]);

  useEffect(() => {
    const t = setTimeout(load, search ? 250 : 0);
    return () => clearTimeout(t);
  }, [load, search]);

  const confirmRemove = async () => {
    if (!removeTarget) return;
    setRemoving(true);
    try {
      await connectionService.removeConnection(removeTarget.requestId);
      setItems((prev) => prev.filter((x) => x.requestId !== removeTarget.requestId));
      showToast(`Removed connection with ${removeTarget.displayName}.`);
      setRemoveTarget(null);
    } catch (err) {
      showToast(err?.message || 'Could not remove connection.', 'error');
    } finally {
      setRemoving(false);
    }
  };

  return (
    <div className="fm-page">
      <header className="fm-header">
        <h1 className="fm-header__title">Connections</h1>
      </header>

      <FlatmateTabs activeTab="connections" />

      {items.length > 0 && (
        <div className="fm-search-wrap">
          <Search size={16} className="fm-search-icon" />
          <input
            type="text"
            className="fm-search-input"
            placeholder="Search connections"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
      )}

      {!loading && items.length === 0 ? (
        <FlatmateEmptyState
          icon={Users}
          title="No connections yet"
          description="Send a request to someone you'd like to share a home with."
          primaryLabel="Discover people"
          onPrimary={() => navigate('/find-flatmate')}
        />
      ) : (
        <div className="fm-req-list">
          {items.map((item) => (
            <ConnectionRequestCard
              key={item.requestId}
              item={item}
              mode="connected"
              onOpenProfile={(pid) => setActiveProfileId(pid)}
              onRemove={(it) => setRemoveTarget(it)}
            />
          ))}
        </div>
      )}

      <FlatmateProfileModal
        profileId={activeProfileId}
        onClose={() => setActiveProfileId(null)}
        onBlocked={(pid) => setItems((prev) => prev.filter((x) => x.profileId !== pid))}
        onConnectionChange={() => load()}
      />

      {removeTarget && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="fm-rm-conn-title">
          <div className="fm-modal-backdrop" onClick={() => !removing && setRemoveTarget(null)} />
          <div className="fm-modal-card fm-modal-card--sm">
            <h3 id="fm-rm-conn-title" className="fm-modal-title">Remove connection?</h3>
            <p className="fm-modal-desc">
              You will no longer be connected with {removeTarget.displayName}.
            </p>
            <div className="fm-modal-foot">
              <button type="button" className="fm-btn-outline-sm" disabled={removing} onClick={() => setRemoveTarget(null)}>
                Cancel
              </button>
              <button type="button" className="fm-btn-danger" disabled={removing} onClick={confirmRemove}>
                {removing ? 'Removing…' : 'Remove connection'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
