import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Heart, Search } from 'lucide-react';
import { savedFlatmateService } from '../services/savedFlatmateService';
import { useFlatmateContext } from '../context/FlatmateContext';
import { FlatmateTabs } from '../components/FlatmateTabs';
import { FlatmateGrid } from '../components/FlatmateGrid';
import { FlatmateProfileModal } from '../components/FlatmateProfileModal';
import { FlatmateEmptyState } from '../components/FlatmateEmptyState';
import '../styles/flatmate.css';
import '../styles/flatmateFilters.css';
import '../styles/flatmateCard.css';
import '../styles/flatmateProfile.css';
import '../styles/connections.css';

export function SavedFlatmatesPage() {
  const navigate = useNavigate();
  const { savedIds } = useFlatmateContext();
  const [items, setItems] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [activeProfileId, setActiveProfileId] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await savedFlatmateService.list({ search, page: 0, size: 24 });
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

  // Immediately hide profiles unsaved via heart button
  const visibleItems = items.filter((i) => savedIds.has(i.profileId));

  return (
    <div className="fm-page">
      <header className="fm-header">
        <h1 className="fm-header__title">Saved people</h1>
      </header>

      <FlatmateTabs activeTab="saved" />

      {items.length > 0 && (
        <div className="fm-search-wrap">
          <Search size={16} className="fm-search-icon" />
          <input
            type="text"
            className="fm-search-input"
            placeholder="Search saved people"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
      )}

      {!loading && visibleItems.length === 0 ? (
        <FlatmateEmptyState
          icon={Heart}
          title="No saved profiles yet"
          description="Save profiles you'd like to revisit."
          primaryLabel="Discover people"
          onPrimary={() => navigate('/find-flatmate')}
        />
      ) : (
        <FlatmateGrid
          items={visibleItems}
          isLoading={loading}
          onOpen={(pid) => setActiveProfileId(pid)}
          onOpenCompatibility={(pid) => setActiveProfileId(pid)}
          onConnectionChange={(pid, next) =>
            setItems((prev) =>
              prev.map((it) =>
                it.profileId === pid
                  ? { ...it, connectionStatus: next.status, connectionRequestId: next.requestId, incomingRequest: next.incomingRequest }
                  : it
              )
            )
          }
        />
      )}

      <FlatmateProfileModal
        profileId={activeProfileId}
        onClose={() => setActiveProfileId(null)}
        onBlocked={(pid) => setItems((p) => p.filter((x) => x.profileId !== pid))}
      />
    </div>
  );
}
