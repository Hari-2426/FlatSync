import { useEffect, useState } from 'react';
import { ImageOff } from 'lucide-react';
import { listingImageService } from '../services/listingImageService';

/**
 * Fetches an authenticated listing image as a temporary Blob URL so draft and
 * private photographs remain strictly protected by Bearer JWT authorization.
 */
export function ListingAuthImage({ src, alt = 'Property photograph', className = '' }) {
  const [objectUrl, setObjectUrl] = useState(null);
  const [isLoading, setIsLoading] = useState(Boolean(src));
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    if (!src) {
      setObjectUrl(null);
      setIsLoading(false);
      setFailed(false);
      return undefined;
    }

    let cancelled = false;
    let created = null;
    setIsLoading(true);
    setFailed(false);

    listingImageService
      .fetchObjectUrl(src)
      .then((url) => {
        if (cancelled) {
          if (url) URL.revokeObjectURL(url);
          return;
        }
        if (url) {
          created = url;
          setObjectUrl(url);
        } else {
          setFailed(true);
        }
      })
      .catch(() => {
        if (!cancelled) setFailed(true);
      })
      .finally(() => {
        if (!cancelled) setIsLoading(false);
      });

    return () => {
      cancelled = true;
      if (created) URL.revokeObjectURL(created);
    };
  }, [src]);

  if (!src || failed) {
    return <ImageOff size={22} strokeWidth={1.6} aria-hidden="true" />;
  }

  if (isLoading || !objectUrl) {
    return (
      <div
        aria-busy="true"
        aria-label="Loading photograph"
        style={{ width: '100%', height: '100%', background: '#F3F4F6' }}
      />
    );
  }

  return <img src={objectUrl} alt={alt} className={className} />;
}
