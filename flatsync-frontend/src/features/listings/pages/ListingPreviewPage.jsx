import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Pencil } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { Skeleton } from '../../../components/ui/Skeleton';
import { listingService } from '../services/listingService';
import { ListingStatusBadge } from '../components/ListingStatusBadge';
import { ListingPreview } from '../components/ListingPreview';
import '../styles/listing.css';
import '../styles/listingPreview.css';

export function ListingPreviewPage() {
  const { listingId } = useParams();
  const navigate = useNavigate();
  const [preview, setPreview] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;
    setIsLoading(true);
    listingService
      .getPreview(listingId, true)
      .then((res) => {
        if (!cancelled) setPreview(res);
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || 'Could not load listing preview.');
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
      <div className="ls-page">
        <Skeleton width="200px" height={32} />
        <Skeleton width="100%" height={320} radius="16px" />
      </div>
    );
  }

  if (error || !preview) {
    return (
      <div className="ls-form-surface" role="alert">
        <p className="pf-notice-banner pf-notice-banner--error">{error || 'Listing not found.'}</p>
        <Button variant="primary" size="sm" onClick={() => navigate('/listings')}>
          Back to My Listings
        </Button>
      </div>
    );
  }

  return (
    <div className="ls-page" style={{ maxWidth: 1020, paddingBottom: 48 }}>
      <header className="ls-header">
        <div>
          <button
            type="button"
            className="pf-back-link"
            onClick={() => navigate('/listings')}
          >
            <ArrowLeft size={15} /> Back to My Listings
          </button>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginTop: 4 }}>
            <h1 className="ls-header__title">{preview.listingTitle || 'Untitled listing'}</h1>
            <ListingStatusBadge status={preview.status} />
          </div>
        </div>

        <Button
          variant="primary"
          size="sm"
          onClick={() => navigate(`/listings/${listingId}/edit?step=space`)}
        >
          <Pencil size={14} /> Edit listing
        </Button>
      </header>

      <div className="lsw-card">
        <ListingPreview
          draft={preview}
          publisherFirstName={preview.publisherFirstName}
          editable={false}
          onEditStep={(stepId) => navigate(`/listings/${listingId}/edit?step=${stepId}`)}
        />
      </div>
    </div>
  );
}
