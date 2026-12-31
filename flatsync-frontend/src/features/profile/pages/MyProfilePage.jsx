import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { CheckCircle2 } from 'lucide-react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { authService } from '../../authentication/services/authService';
import { useAppProfile } from '../../../context/AppProfileContext';
import { DiscardChangesModal } from '../../../components/modals/DiscardChangesModal';
import { Skeleton } from '../../../components/ui/Skeleton';
import { Button } from '../../../components/ui/Button';
import { profileTabContentVariants } from '../../../animations/profileVariants';
import { profileService } from '../services/profileService';
import { preferenceService } from '../../preferences/services/preferenceService';
import { PROFILE_TABS, resolveValidProfileTab } from '../constants/profileTabs';
import { useUnsavedChanges } from '../hooks/useUnsavedChanges';
import { ProfileHeader } from '../components/ProfileHeader';
import { ProfileOverview } from '../components/ProfileOverview';
import { ProfileTabs } from '../components/ProfileTabs';
import { UserDetailsSection } from '../categories/UserDetailsSection';
import { PurposePreferencesSection } from '../categories/PurposePreferencesSection';
import { HousingPreferencesSection } from '../categories/HousingPreferencesSection';
import { LifestylePreferencesSection } from '../categories/LifestylePreferencesSection';
import { AccountSecuritySection } from '../categories/AccountSecuritySection';
import { PrivacyVisibilitySection } from '../components/PrivacyVisibilitySection';
import { useFlatmateContext } from '../../flatmate/context/FlatmateContext';
import '../styles/profile.css';
import '../styles/profileForms.css';

export function MyProfilePage() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const { updateUserSummary, clearSessionLocal, openAuthModal, switchAuthView } = useAuth();
  const {
    profile,
    avatarSrc,
    isLoading,
    error,
    refreshProfile,
    clearProfileState,
  } = useAppProfile();

  const [editingKey, setEditingKey] = useState(null);
  const [isDirty, setIsDirty] = useState(false);
  const [toast, setToast] = useState('');
  const [pendingAction, setPendingAction] = useState(null);
  const [purposePrompt, setPurposePrompt] = useState(null); // 'added' | 'removed' | null
  const toastTimerRef = useRef(null);
  const { isVisible, isUpdating, updateVisibility, openVisibilityModal } = useFlatmateContext();

  useUnsavedChanges(isDirty);

  const requiresDiscovery = Boolean(profile?.purposes?.requiresDiscoverySteps);
  const visibleTabs = useMemo(
    () => PROFILE_TABS.filter((tab) => !tab.requiresDiscovery || requiresDiscovery),
    [requiresDiscovery]
  );

  const rawTab = searchParams.get('tab');
  const activeTab = resolveValidProfileTab(rawTab, requiresDiscovery);

  // Normalize invalid or hidden ?tab= URLs cleanly once profile loads
  useEffect(() => {
    if (isLoading || !profile) return;
    if (rawTab !== activeTab) {
      setSearchParams({ tab: activeTab }, { replace: true });
    }
  }, [rawTab, activeTab, isLoading, profile, setSearchParams]);

  useEffect(() => () => clearTimeout(toastTimerRef.current), []);

  const showToast = useCallback((message) => {
    clearTimeout(toastTimerRef.current);
    setToast(message);
    toastTimerRef.current = setTimeout(() => setToast(''), 3400);
  }, []);

  const guardAction = useCallback(
    (action, forceDirty) => {
      const dirty = forceDirty !== undefined ? forceDirty : isDirty;
      if (dirty) {
        setPendingAction(() => action);
      } else {
        action();
      }
    },
    [isDirty]
  );

  const handleSelectTab = useCallback(
    (nextTab) => {
      if (nextTab === activeTab) return;
      guardAction(() => {
        setEditingKey(null);
        setIsDirty(false);
        setSearchParams({ tab: nextTab });
      });
    },
    [activeTab, guardAction, setSearchParams]
  );

  const handleStartEdit = useCallback(
    (key) => {
      if (editingKey === key) return;
      guardAction(() => {
        setIsDirty(false);
        setEditingKey(key);
      });
    },
    [editingKey, guardAction]
  );

  const handleRequestCancel = useCallback(
    (dirty) => {
      guardAction(() => {
        setEditingKey(null);
        setIsDirty(false);
      }, dirty);
    },
    [guardAction]
  );

  const handleDiscardConfirmed = () => {
    const fn = pendingAction;
    setPendingAction(null);
    setEditingKey(null);
    setIsDirty(false);
    fn?.();
  };

  // Save handlers (each updates only its own category)
  const handleSavePersonal = async (payload) => {
    await profileService.updatePersonalInfo(payload);
    updateUserSummary?.({ fullName: payload.fullName });
    await refreshProfile({ silent: true });
    setEditingKey(null);
    setIsDirty(false);
    showToast('Personal information updated.');
  };

  const handleSaveAddress = async (payload) => {
    await profileService.updateAddress(payload);
    await refreshProfile({ silent: true });
    setEditingKey(null);
    setIsDirty(false);
    showToast('Address information saved.');
  };

  const handleSavePurposes = async (selectedPurposes) => {
    const prevList = profile?.purposes?.purposes || [];
    const hadFlatmate = prevList.includes('FIND_FLATMATE');
    const hasFlatmate = selectedPurposes.includes('FIND_FLATMATE');

    await profileService.updatePurposes(selectedPurposes);
    await refreshProfile({ silent: true });
    setEditingKey(null);
    setIsDirty(false);
    showToast('Purposes updated.');

    if (!hadFlatmate && hasFlatmate && !isVisible) {
      setPurposePrompt('added');
    } else if (hadFlatmate && !hasFlatmate && isVisible) {
      setPurposePrompt('removed');
    }
  };

  const handleSaveHousing = async (payload) => {
    await preferenceService.updateDiscovery(payload);
    await refreshProfile({ silent: true });
    setEditingKey(null);
    setIsDirty(false);
    showToast('Housing preferences saved.');
  };

  const handleSaveLifestyle = async (payload) => {
    await preferenceService.updateLifestyle(payload);
    await refreshProfile({ silent: true });
    setEditingKey(null);
    setIsDirty(false);
    showToast('Lifestyle preferences saved.');
  };

  const handleAvatarUpdated = async (message) => {
    await refreshProfile({ silent: true });
    showToast(message);
  };

  const handlePasswordChangeSubmit = async ({ currentPassword, newPassword }) => {
    const email = profile?.personalInfo?.email || '';
    await authService.changePassword({ currentPassword, newPassword });
    setIsDirty(false);
    setEditingKey(null);
    clearProfileState();
    clearSessionLocal();
    switchAuthView?.('login', {
      email,
      notice: 'Password changed successfully. Please sign in with your new password.',
    });
    openAuthModal?.('login', { email });
    navigate('/', { replace: true });
  };

  const handleEditPhotoShortcut = () => {
    handleSelectTab('user-details');
    setTimeout(() => {
      document.getElementById('pf-section-avatar')?.scrollIntoView({
        behavior: 'smooth',
        block: 'center',
      });
    }, 120);
  };

  if (isLoading && !profile) {
    return (
      <div className="pf-page" aria-busy="true" aria-label="Loading profile">
        <Skeleton width="220px" height={34} />
        <Skeleton width="100%" height={130} radius="16px" />
        <Skeleton width="100%" height={46} radius="8px" />
        <Skeleton width="100%" height={240} radius="16px" />
      </div>
    );
  }

  if (error && !profile) {
    return (
      <div className="pf-card" role="alert">
        <h2 className="pf-card__title">Could not load your profile</h2>
        <p className="pf-card__desc" style={{ margin: '8px 0 16px' }}>{error}</p>
        <Button variant="primary" size="sm" onClick={() => refreshProfile()}>
          Try again
        </Button>
      </div>
    );
  }

  return (
    <div className="pf-page">
      <ProfileHeader />

      <ProfileOverview
        personalInfo={profile?.personalInfo}
        avatarSrc={avatarSrc}
        completion={profile?.completion}
        onNavigateTab={handleSelectTab}
        onEditPhoto={handleEditPhotoShortcut}
      />

      <ProfileTabs
        tabs={visibleTabs}
        activeTab={activeTab}
        onSelectTab={handleSelectTab}
      />

      <AnimatePresence mode="wait" initial={false}>
        <motion.div
          key={activeTab}
          id={`pf-panel-${activeTab}`}
          role="tabpanel"
          aria-labelledby={`pf-tab-${activeTab}`}
          variants={profileTabContentVariants}
          initial="initial"
          animate="animate"
          exit="exit"
        >
          {activeTab === 'user-details' && (
            <UserDetailsSection
              personalInfo={profile?.personalInfo}
              address={profile?.address}
              avatarSrc={avatarSrc}
              editingKey={editingKey}
              onStartEdit={handleStartEdit}
              onRequestCancel={handleRequestCancel}
              onDirtyChange={setIsDirty}
              onSavePersonal={handleSavePersonal}
              onSaveAddress={handleSaveAddress}
              onAvatarUpdated={handleAvatarUpdated}
            />
          )}

          {activeTab === 'purpose' && (
            <PurposePreferencesSection
              purposes={profile?.purposes?.purposes || []}
              requiresDiscovery={requiresDiscovery}
              isEditing={editingKey === 'purpose'}
              onStartEdit={handleStartEdit}
              onRequestCancel={handleRequestCancel}
              onDirtyChange={setIsDirty}
              onSave={handleSavePurposes}
            />
          )}

          {activeTab === 'housing' && requiresDiscovery && (
            <HousingPreferencesSection
              discovery={profile?.discoveryPreferences}
              isEditing={editingKey === 'housing'}
              onStartEdit={handleStartEdit}
              onRequestCancel={handleRequestCancel}
              onDirtyChange={setIsDirty}
              onSave={handleSaveHousing}
            />
          )}

          {activeTab === 'lifestyle' && requiresDiscovery && (
            <LifestylePreferencesSection
              lifestyle={profile?.lifestylePreferences}
              isEditing={editingKey === 'lifestyle'}
              onStartEdit={handleStartEdit}
              onRequestCancel={handleRequestCancel}
              onDirtyChange={setIsDirty}
              onSave={handleSaveLifestyle}
            />
          )}

          {activeTab === 'privacy' && (
            <PrivacyVisibilitySection />
          )}

          {activeTab === 'security' && (
            <AccountSecuritySection
              personalInfo={profile?.personalInfo}
              isChangingPassword={editingKey === 'password'}
              onStartChangePassword={() => handleStartEdit('password')}
              onRequestCancelPassword={handleRequestCancel}
              onDirtyChange={setIsDirty}
              onPasswordChangeSubmit={handlePasswordChangeSubmit}
            />
          )}
        </motion.div>
      </AnimatePresence>

      <DiscardChangesModal
        isOpen={Boolean(pendingAction)}
        onKeepEditing={() => setPendingAction(null)}
        onDiscard={handleDiscardConfirmed}
      />

      {purposePrompt === 'added' && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="pf-fm-added-title">
          <div className="fm-modal-backdrop" onClick={() => setPurposePrompt(null)} />
          <div className="fm-modal-card fm-modal-card--sm">
            <h3 id="pf-fm-added-title" className="fm-modal-title">Configure flatmate visibility?</h3>
            <p className="fm-modal-desc">
              You added Find a Flatmate to your goals. Your profile remains hidden until you choose to make it visible.
            </p>
            <div className="fm-modal-foot">
              <button type="button" className="fm-btn-outline-sm" onClick={() => setPurposePrompt(null)}>
                Stay hidden
              </button>
              <button
                type="button"
                className="fm-btn-primary-sm"
                onClick={() => {
                  setPurposePrompt(null);
                  openVisibilityModal();
                }}
              >
                Set up visibility
              </button>
            </div>
          </div>
        </div>
      )}

      {purposePrompt === 'removed' && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="pf-fm-removed-title">
          <div className="fm-modal-backdrop" onClick={() => !isUpdating && setPurposePrompt(null)} />
          <div className="fm-modal-card fm-modal-card--sm">
            <h3 id="pf-fm-removed-title" className="fm-modal-title">Hide your flatmate profile too?</h3>
            <p className="fm-modal-desc">
              You removed Find a Flatmate from your goals, but your discovery profile is currently visible to others. Would you like to hide it now? Your existing connections will stay unchanged.
            </p>
            <div className="fm-modal-foot">
              <button type="button" className="fm-btn-outline-sm" disabled={isUpdating} onClick={() => setPurposePrompt(null)}>
                Keep visible
              </button>
              <button
                type="button"
                className="fm-btn-primary-sm"
                disabled={isUpdating}
                onClick={async () => {
                  const res = await updateVisibility('HIDDEN');
                  if (res.ok) setPurposePrompt(null);
                }}
              >
                {isUpdating ? 'Hiding…' : 'Hide profile'}
              </button>
            </div>
          </div>
        </div>
      )}

      <AnimatePresence>
        {toast && (
          <motion.div
            className="pf-toast"
            role="status"
            aria-live="polite"
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 12 }}
          >
            <CheckCircle2 size={17} className="pf-toast__icon" />
            <span>{toast}</span>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
