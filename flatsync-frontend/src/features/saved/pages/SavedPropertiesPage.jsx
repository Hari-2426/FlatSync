import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Heart, Search } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { savedPropertyService } from '../services/savedPropertyService';
import { useSavedProperties } from '../hooks/useSavedProperties';
import { PropertyGrid } from '../../discovery/components/PropertyGrid';
import '../../discovery/styles/discovery.css';

export function SavedPropertiesPage() {
  const navigate = useNavigate();
  const { savedIds } = useSavedProperties();
  const [search, setSearch] = useState('');
  const [listingType, setListingType] = useState('');
  const [sort, setSort] = useState('RECENT');
  const [items, setItems] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState('');

  const loadSaved = useCallback(async () => {
    setIsLoading(true);
    setError('');
    try {
      const res = await savedPropertyService.list({ search, listingType, sort, page: 0, size: 36 });
      setItems(res?.items || []);
    } catch (err) {
      setError(err?.message || 'Could not load your saved flats.');
    } finally {
      setIsLoading(false);
    }
  }, [search, listingType, sort]);

  useEffect(() => {
    const t = setTimeout(loadSaved, search ? 260 : 0);
    return () => clearTimeout(t);
  }, [loadSaved, search]);

  // Immediately drop cards when unsaved from the heart button on this page
  const visibleItems = items.filter((item) => savedIds.has(item.listingId));

  return (
    <div className="fd-page">
      <header className="fd-header">
        <h1 className="fd-header__title">Saved flats</h1>
        <Button variant="secondary" size="sm" onClick={() => navigate('/find-flat')}>
          Explore flats
        </Button>
      </header>

      {items.length > 0 && (
        <div className="fd-saved-toolbar">
          <div className="fd-search-wrap" style={{ flex: 1 }}>
            <Search size={17} strokeWidth={1.9} className="fd-search-icon" aria-hidden="true" />
            <input
              type="search"
              placeholder="Search saved flats"
              className="fd-search-input"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>

          <select
            className="fd-control-select"
            value={listingType}
            aria-label="Filter by space type"
            onChange={(e) => setListingType(e.target.value)}
          >
            <option value="">All spaces</option>
            <option value="ENTIRE_FLAT">Entire flat</option>
            <option value="PRIVATE_ROOM">Private room</option>
            <option value="SHARED_ROOM">Shared room</option>
          </select>

          <select
            className="fd-control-select"
            value={sort}
            aria-label="Sort saved flats"
            onChange={(e) => setSort(e.target.value)}
          >
            <option value="RECENT">Recently saved</option>
            <option value="RENT_ASC">Lowest rent</option>
            <option value="RENT_DESC">Highest rent</option>
          </select>
        </div>
      )}

      {error ? (
        <div className="fd-empty" role="alert">
          <h2 className="fd-empty__title">Unable to load saved flats</h2>
          <p className="fd-empty__desc">{error}</p>
          <div className="fd-empty__actions">
            <Button variant="primary" size="sm" onClick={loadSaved}>Retry</Button>
          </div>
        </div>
      ) : !isLoading && visibleItems.length === 0 ? (
        <div className="fd-empty">
          <div className="fd-empty__icon" aria-hidden="true">
            <Heart size={26} strokeWidth={1.7} />
          </div>
          <h2 className="fd-empty__title">No saved flats yet</h2>
          <p className="fd-empty__desc">Save the places you like and find them here.</p>
          <div className="fd-empty__actions">
            <Button variant="primary" size="sm" onClick={() => navigate('/find-flat')}>
              Explore flats
            </Button>
          </div>
        </div>
      ) : (
        <PropertyGrid
          items={visibleItems}
          isLoading={isLoading}
          onOpenProperty={(id) => navigate(`/find-flat/${id}`, { state: { fromSearch: '/saved' } })}
        />
      )}
    </div>
  );
}
