import { useEffect, useState } from 'react';
import { getAccessToken, getApiBaseUrl } from '../../../services/apiClient';

const avatarBlobCache = new Map();

export function clearAvatarCache(src) {
  if (src) {
    const url = avatarBlobCache.get(src);
    if (url) URL.revokeObjectURL(url);
    avatarBlobCache.delete(src);
    return;
  }
  avatarBlobCache.forEach((url) => URL.revokeObjectURL(url));
  avatarBlobCache.clear();
}

function getInitials(name) {
  const parts = String(name || 'F').trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'F';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function FlatmateAvatar({ src, name, size = 72, className = '' }) {
  const [objectUrl, setObjectUrl] = useState(() => (src ? avatarBlobCache.get(src) || null : null));
  const [loaded, setLoaded] = useState(() => Boolean(src && avatarBlobCache.has(src)));
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    setFailed(false);
    if (!src) {
      setObjectUrl(null);
      setLoaded(false);
      return undefined;
    }
    if (avatarBlobCache.has(src)) {
      setObjectUrl(avatarBlobCache.get(src));
      setLoaded(true);
      return undefined;
    }

    setLoaded(false);
    let cancelled = false;
    const token = getAccessToken();
    const fullUrl = src.startsWith('http')
      ? src
      : `${getApiBaseUrl().replace(/\/api\/v1$/, '')}${src}`;

    fetch(fullUrl, {
      method: 'GET',
      headers: token ? { Authorization: `Bearer ${token}` } : {},
      credentials: 'include',
    })
      .then((res) => (res.ok ? res.blob() : null))
      .then((blob) => {
        if (cancelled || !blob) return;
        const url = URL.createObjectURL(blob);
        avatarBlobCache.set(src, url);
        setObjectUrl(url);
      })
      .catch(() => {
        if (!cancelled) setFailed(true);
      });

    return () => {
      cancelled = true;
    };
  }, [src]);

  const style = { width: size, height: size, fontSize: Math.round(size * 0.34) };

  if (objectUrl && !failed) {
    return (
      <img
        src={objectUrl}
        alt={name || 'Flatmate avatar'}
        className={`fm-avatar fm-avatar--img ${className}`.trim()}
        style={{
          ...style,
          opacity: loaded ? 1 : 0,
          transition: 'opacity 180ms ease',
        }}
        onLoad={() => setLoaded(true)}
        onError={() => setFailed(true)}
      />
    );
  }

  return (
    <span className={`fm-avatar fm-avatar--initials ${className}`.trim()} style={style} aria-hidden="true">
      {getInitials(name)}
    </span>
  );
}
