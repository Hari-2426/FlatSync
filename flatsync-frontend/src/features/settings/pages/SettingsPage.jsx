import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { Ban, CheckCircle2, Eye, LogOut, ShieldCheck, User } from 'lucide-react';
import { useAppProfile } from '../../../context/AppProfileContext';
import { useLogout } from '../../../hooks/useLogout';
import { Button } from '../../../components/ui/Button';
import { moderationService } from '../../flatmate/services/moderationService';
import { useFlatmateContext } from '../../flatmate/context/FlatmateContext';
import { VisibilityStatusBadge } from '../../flatmate/components/VisibilityStatusBadge';
import { VisibilityToggle } from '../../flatmate/components/VisibilityToggle';
import { HideProfileConfirmation } from '../../flatmate/components/HideProfileConfirmation';
import { NotificationPreferences } from '../../notification/components/NotificationPreferences';
import '../../notification/styles/notificationPreferences.css';
import '../../flatmate/styles/flatmate.css';
import '../../flatmate/styles/flatmateProfile.css';
import '../../flatmate/styles/visibility.css';
import '../styles/settings.css';

/**
 * Settings page foundation.
 * Links to working profile & logout actions; clearly labels unimplemented
 * backend preference APIs as "Coming soon" rather than faking persistence.
 */
export function SettingsPage() {
  const navigate = useNavigate();
  const { hash } = useLocation();
  const { openLogoutModal } = useLogout();
  const { fullName, email, emailVerified } = useAppProfile();
  const {
    isVisible,
    isLoading: isVisLoading,
    isUpdating: isVisUpdating,
    updateVisibility,
    openVisibilityModal,
    openPreviewModal,
  } = useFlatmateContext();

  const [hideConfirmOpen, setHideConfirmOpen] = useState(false);
  const [blockedUsers, setBlockedUsers] = useState([]);
  const [blockedLoading, setBlockedLoading] = useState(true);
  const [blockedError, setBlockedError] = useState('');
  const [unblockingId, setUnblockingId] = useState(null);

  const loadBlocked = useCallback(async (signal) => {
    setBlockedLoading(true);
    setBlockedError('');
    try {
      const list = await moderationService.listBlocked({ signal });
      setBlockedUsers(Array.isArray(list) ? list : []);
    } catch (err) {
      if (err?.name !== 'AbortError') {
        setBlockedError('Unable to load blocked users right now.');
      }
    } finally {
      if (!signal?.aborted) setBlockedLoading(false);
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    loadBlocked(controller.signal);
    return () => controller.abort();
  }, [loadBlocked]);

  useEffect(() => {
    if (hash === '#notifications-settings') {
      setTimeout(() => {
        document.getElementById('notifications-settings')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }, 120);
    }
  }, [hash]);

  const handleUnblock = async (entry) => {
    if (!entry?.profileId) return;
    setUnblockingId(entry.profileId);
    setBlockedError('');
    try {
      await moderationService.unblock(entry.profileId);
      setBlockedUsers((prev) => prev.filter((item) => item.profileId !== entry.profileId));
    } catch (err) {
      setBlockedError(err?.message || 'Could not unblock user.');
    } finally {
      setUnblockingId(null);
    }
  };

  const handleLogout = () => {
    openLogoutModal();
  };

  return (
    <div className="st-page">
      <header className="st-header">
        <h1 className="fs-page-title">Settings</h1>
        <p className="st-subtitle">
          Manage your FlatSync account, notifications, privacy, and session security.
        </p>
      </header>

      {/* Account */}
      <section className="st-group" aria-label="Account settings">
        <div className="st-group__head">
          <div className="st-group__title-wrap">
            <span className="st-group__icon"><User size={17} strokeWidth={1.8} /></span>
            <h2 className="st-group__title">Account</h2>
          </div>
        </div>
        <div className="st-row">
          <div className="st-row__info">
            <p className="st-row__label">{fullName || 'FlatSync Member'}</p>
            <p className="st-row__desc">Edit your profile details, photo, goals, and living preferences.</p>
          </div>
          <Button variant="secondary" size="sm" onClick={() => navigate('/profile')}>
            Manage profile
          </Button>
        </div>
        <div className="st-row">
          <div className="st-row__info">
            <p className="st-row__label">Email address</p>
            <p className="st-row__desc">{email}</p>
          </div>
          {emailVerified && (
            <span className="st-verified">
              <CheckCircle2 size={13} /> Verified
            </span>
          )}
        </div>
      </section>

      {/* Notifications */}
      <NotificationPreferences />

      {/* Privacy */}
      <section className="st-group" aria-label="Privacy preferences">
        <div className="st-group__head">
          <div className="st-group__title-wrap">
            <span className="st-group__icon"><Eye size={17} strokeWidth={1.8} /></span>
            <h2 className="st-group__title">Privacy</h2>
          </div>
        </div>
        <div className="st-row">
          <div className="st-row__info">
            <p className="st-row__label">Flatmate discovery visibility</p>
            <p className="st-row__desc">
              Control whether other FlatSync users can discover your profile and send connection requests.
            </p>
          </div>
          <div className="pv-toggle-cluster">
            <VisibilityStatusBadge isVisible={isVisible} isLoading={isVisLoading} />
            {!isVisLoading && (
              <VisibilityToggle
                id="st-discovery-visibility-toggle"
                checked={isVisible}
                isUpdating={isVisUpdating}
                label={isVisible ? 'Hide profile from flatmate discovery' : 'Make profile visible in flatmate discovery'}
                onChange={(nextChecked) => {
                  if (nextChecked) openVisibilityModal();
                  else setHideConfirmOpen(true);
                }}
              />
            )}
          </div>
        </div>
        <div className="st-row">
          <div className="st-row__info">
            <p className="st-row__label">Manage shared information</p>
            <p className="st-row__desc">
              Choose which lifestyle preferences appear on your discovery profile. Email, mobile number, DOB, and address always stay private.
            </p>
          </div>
          <Button variant="secondary" size="sm" onClick={() => navigate('/profile?tab=privacy')}>
            Manage privacy
          </Button>
        </div>
        <div className="st-row">
          <div className="st-row__info">
            <p className="st-row__label">Preview flatmate profile</p>
            <p className="st-row__desc">
              See exactly how your profile appears to other eligible FlatSync members.
            </p>
          </div>
          <Button variant="secondary" size="sm" onClick={openPreviewModal}>
            Preview profile
          </Button>
        </div>
        <div className="st-row st-row--stack">
          <div className="st-row__info">
            <p className="st-row__label st-row__label--icon">
              <Ban size={14} strokeWidth={1.9} aria-hidden="true" />
              <span>Blocked users</span>
            </p>
            <p className="st-row__desc">
              Blocked users cannot view your flatmate profile or send requests. Unblocking does not restore previous connections or saved profiles.
            </p>
          </div>

          {blockedError && (
            <p className="st-inline-error" role="alert">{blockedError}</p>
          )}

          {blockedLoading ? (
            <p className="st-muted-note">Loading blocked users…</p>
          ) : blockedUsers.length === 0 ? (
            <p className="st-muted-note">You haven&apos;t blocked anyone.</p>
          ) : (
            <ul className="st-blocked-list">
              {blockedUsers.map((entry) => (
                <li key={entry.blockId || entry.profileId} className="st-blocked-item">
                  <div className="st-blocked-item__info">
                    <span className="st-blocked-item__name">{entry.displayName || 'FlatSync Member'}</span>
                    {entry.blockedAt && (
                      <span className="st-blocked-item__date">
                        Blocked {new Date(entry.blockedAt).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })}
                      </span>
                    )}
                  </div>
                  <Button
                    variant="secondary"
                    size="sm"
                    disabled={unblockingId === entry.profileId}
                    onClick={() => handleUnblock(entry)}
                  >
                    {unblockingId === entry.profileId ? 'Unblocking…' : 'Unblock'}
                  </Button>
                </li>
              ))}
            </ul>
          )}
        </div>
      </section>

      {/* Security */}
      <section className="st-group" aria-label="Security settings">
        <div className="st-group__head">
          <div className="st-group__title-wrap">
            <span className="st-group__icon"><ShieldCheck size={17} strokeWidth={1.8} /></span>
            <h2 className="st-group__title">Security</h2>
          </div>
        </div>
        <div className="st-row">
          <div className="st-row__info">
            <p className="st-row__label">Active session</p>
            <p className="st-row__desc">
              Protected by HttpOnly server-managed sessions and rotating refresh tokens.
            </p>
          </div>
          <Button variant="secondary" size="sm" onClick={handleLogout}>
            <LogOut size={14} strokeWidth={1.8} />
            <span>Log out</span>
          </Button>
        </div>
      </section>

      <HideProfileConfirmation
        isOpen={hideConfirmOpen}
        isUpdating={isVisUpdating}
        onCancel={() => setHideConfirmOpen(false)}
        onConfirm={async () => {
          const res = await updateVisibility('HIDDEN');
          if (res.ok) setHideConfirmOpen(false);
        }}
      />
    </div>
  );
}
