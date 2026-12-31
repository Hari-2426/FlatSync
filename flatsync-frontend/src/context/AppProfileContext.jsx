import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../features/authentication/hooks/useAuth';
import { profileService } from '../features/profile/services/profileService';

const AppProfileContext = createContext(null);

/**
 * Shared profile state for the authenticated AppLayout shell.
 * Fetches GET /api/v1/profile/me once per authenticated session and manages
 * the authenticated avatar Blob URL lifecycle so Navbar, ProfileDropdown,
 * DashboardPage, SettingsPage, and MyProfilePage stay in sync without
 * duplicate network requests.
 */
export function AppProfileProvider({ children }) {
  const { isAuthenticated, user } = useAuth();
  const [profile, setProfile] = useState(null);
  const [avatarSrc, setAvatarSrc] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState('');
  const avatarUrlRef = useRef(null);
  const loadedForUserIdRef = useRef(null);

  const revokeCurrentAvatar = useCallback(() => {
    if (avatarUrlRef.current) {
      URL.revokeObjectURL(avatarUrlRef.current);
      avatarUrlRef.current = null;
    }
  }, []);

  const refreshProfile = useCallback(async ({ silent = false } = {}) => {
    if (!isAuthenticated) {
      setProfile(null);
      setError('');
      setIsLoading(false);
      return null;
    }
    if (!silent) {
      setIsLoading(true);
    }
    setError('');
    try {
      const data = await profileService.getMyProfile();
      setProfile(data);
      return data;
    } catch (err) {
      setError(err.message || 'Could not load your profile.');
      return null;
    } finally {
      setIsLoading(false);
    }
  }, [isAuthenticated]);

  useEffect(() => {
    if (!isAuthenticated) {
      loadedForUserIdRef.current = null;
      setProfile(null);
      setAvatarSrc(null);
      revokeCurrentAvatar();
      setIsLoading(false);
      return;
    }

    const uid = user?.id || 'authenticated';
    if (loadedForUserIdRef.current === uid) return;
    loadedForUserIdRef.current = uid;
    refreshProfile();
  }, [isAuthenticated, user?.id, refreshProfile, revokeCurrentAvatar]);

  // Fetch authenticated avatar image whenever its path changes
  const imagePath = profile?.personalInfo?.profileImageUrl || null;
  useEffect(() => {
    let cancelled = false;

    if (!imagePath || !isAuthenticated) {
      revokeCurrentAvatar();
      setAvatarSrc(null);
      return undefined;
    }

    profileService
      .fetchAvatarObjectUrl(imagePath)
      .then((nextUrl) => {
        if (cancelled) {
          if (nextUrl) URL.revokeObjectURL(nextUrl);
          return;
        }
        revokeCurrentAvatar();
        if (nextUrl) {
          avatarUrlRef.current = nextUrl;
          setAvatarSrc(nextUrl);
        } else {
          setAvatarSrc(null);
        }
      })
      .catch(() => {
        if (!cancelled) setAvatarSrc(null);
      });

    return () => {
      cancelled = true;
    };
  }, [imagePath, isAuthenticated, revokeCurrentAvatar]);

  // Cleanup on unmount
  useEffect(() => () => revokeCurrentAvatar(), [revokeCurrentAvatar]);

  const clearProfileState = useCallback(() => {
    loadedForUserIdRef.current = null;
    setProfile(null);
    setAvatarSrc(null);
    setError('');
    revokeCurrentAvatar();
  }, [revokeCurrentAvatar]);

  const value = useMemo(
    () => ({
      profile,
      avatarSrc,
      isLoading,
      error,
      refreshProfile,
      clearProfileState,
      firstName: (profile?.personalInfo?.fullName || user?.fullName || 'there').trim().split(/\s+/)[0],
      fullName: profile?.personalInfo?.fullName || user?.fullName || '',
      email: profile?.personalInfo?.email || user?.email || '',
      emailVerified: Boolean(profile?.personalInfo?.emailVerified ?? user?.emailVerified),
      currentCity: profile?.personalInfo?.currentCity || '',
      completionPercentage: profile?.completion?.percentage ?? 0,
      purposes: profile?.purposes?.purposes || [],
    }),
    [profile, avatarSrc, isLoading, error, refreshProfile, clearProfileState, user]
  );

  return (
    <AppProfileContext.Provider value={value}>
      {children}
    </AppProfileContext.Provider>
  );
}

export function useAppProfile() {
  const ctx = useContext(AppProfileContext);
  if (!ctx) {
    throw new Error('useAppProfile must be used inside AppProfileProvider');
  }
  return ctx;
}
