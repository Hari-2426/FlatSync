import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { FlatSyncLogo } from '../../../assets/icons/FlatSyncLogo';
import { useAuth } from '../../authentication/hooks/useAuth';
import { profileService } from '../../profile/services/profileService';
import { preferenceService } from '../../preferences/services/preferenceService';
import { flatmateService } from '../../flatmate/services/flatmateService';
import { onboardingService } from '../services/onboardingService';
import { getDefaultAuthenticatedRoute } from '../../../utils/getDefaultAuthenticatedRoute';
import { OnboardingProgress } from '../components/OnboardingProgress';
import { PersonalInfoStep } from '../components/PersonalInfoStep';
import { PurposeSelectionStep } from '../components/PurposeSelectionStep';
import { LifestyleStep } from '../components/LifestyleStep';
import { LocationBudgetStep } from '../components/LocationBudgetStep';
import { OnboardingSuccess } from '../components/OnboardingSuccess';
import '../styles/onboarding.css';

const BASE_STEPS = ['PERSONAL_INFO', 'PURPOSE_SELECTION'];
const DISCOVERY_STEPS = ['LIFESTYLE_PREFERENCES', 'LOCATION_BUDGET'];

export function OnboardingPage() {
  const navigate = useNavigate();
  const { user, markOnboardingCompleted, updateUserSummary } = useAuth();

  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [profile, setProfile] = useState(null);
  const [lifestyle, setLifestyle] = useState(null);
  const [discovery, setDiscovery] = useState(null);
  const [purposes, setPurposes] = useState([]);
  const [currentStep, setCurrentStep] = useState('PERSONAL_INFO');
  const [visibilityChoice, setVisibilityChoice] = useState(null); // explicit 'VISIBLE' | 'HIDDEN' | null
  const [flatmateIntent, setFlatmateIntent] = useState('NEEDS_ROOM');
  const [isDone, setIsDone] = useState(false);

  const requiresDiscovery =
    purposes.includes('FIND_FLAT') || purposes.includes('FIND_FLATMATE');
  const activeSteps = requiresDiscovery
    ? [...BASE_STEPS, ...DISCOVERY_STEPS]
    : BASE_STEPS;

  const loadData = useCallback(async () => {
    setIsLoading(true);
    setLoadError('');
    try {
      const [profileData, statusData] = await Promise.all([
        profileService.getMyProfile(),
        onboardingService.getStatus(),
      ]);

      if (statusData.onboardingCompleted) {
        markOnboardingCompleted?.();
        navigate(
          getDefaultAuthenticatedRoute({
            onboardingCompleted: true,
            purposes: statusData.selectedPurposes || [],
          }),
          { replace: true }
        );
        return;
      }

      setProfile(profileData);
      setLifestyle(profileData.lifestylePreferences || null);
      setDiscovery(profileData.discoveryPreferences || null);
      const savedPurposes = statusData.selectedPurposes || [];
      setPurposes(savedPurposes);

      // Resume from backend-persisted step
      const step = statusData.onboardingStep || 'PERSONAL_INFO';
      if (step === 'COMPLETED') {
        setCurrentStep('PERSONAL_INFO');
      } else {
        const available = statusData.requiresDiscoverySteps
          ? [...BASE_STEPS, ...DISCOVERY_STEPS]
          : BASE_STEPS;
        setCurrentStep(available.includes(step) ? step : available[0]);
      }
    } catch (err) {
      setLoadError(err.message || 'Unable to load your onboarding progress.');
    } finally {
      setIsLoading(false);
    }
  }, [markOnboardingCompleted, navigate]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleSavePersonalInfo = async (payload) => {
    const saved = await profileService.updatePersonalInfo(payload);
    setProfile((prev) => ({ ...prev, personalInfo: saved }));
    updateUserSummary?.({ fullName: saved.fullName });
    setCurrentStep('PURPOSE_SELECTION');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleSavePurposes = async (selectedPurposes) => {
    const saved = await profileService.updatePurposes(selectedPurposes);
    setPurposes(saved.purposes);
    setProfile((prev) => ({ ...prev, purposes: saved }));

    if (saved.requiresDiscoverySteps) {
      setCurrentStep('LIFESTYLE_PREFERENCES');
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } else {
      await onboardingService.completeOnboarding();
      markOnboardingCompleted?.();
      setIsDone(true);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  };

  const handleSaveLifestyle = async (payload) => {
    const saved = await preferenceService.updateLifestyle(payload);
    setLifestyle(saved);
    setCurrentStep('LOCATION_BUDGET');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleSkipLifestyle = async () => {
    await onboardingService.skipStep('LIFESTYLE_PREFERENCES');
    setCurrentStep('LOCATION_BUDGET');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleFinishWithDiscovery = async (payload) => {
    const saved = await preferenceService.updateDiscovery(payload);
    setDiscovery(saved);
    await onboardingService.completeOnboarding();

    // Only apply flatmate discovery visibility AFTER onboarding completes successfully!
    if (purposes.includes('FIND_FLATMATE')) {
      try {
        await flatmateService.updateMyProfile({
          intent: flatmateIntent || 'NEEDS_ROOM',
          visibility: visibilityChoice === 'VISIBLE' ? 'VISIBLE' : 'HIDDEN',
        });
      } catch {
        // Keep user safely onboarded (defaults to HIDDEN if visibility save failed)
      }
    }

    markOnboardingCompleted?.();
    setIsDone(true);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleSkipDiscoveryAndFinish = async () => {
    await onboardingService.skipStep('LOCATION_BUDGET');
    await onboardingService.completeOnboarding();
    markOnboardingCompleted?.();
    setIsDone(true);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const goBack = () => {
    const idx = activeSteps.indexOf(currentStep);
    if (idx > 0) {
      setCurrentStep(activeSteps[idx - 1]);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  };

  return (
    <div className="ob-page">
      <header className="ob-topbar">
        <button
          type="button"
          className="ob-brand"
          onClick={() => navigate('/')}
          aria-label="FlatSync Home"
        >
          <FlatSyncLogo size={32} />
          <span className="ob-brand__wordmark">FlatSync</span>
        </button>

        <div className="ob-topbar__right">
          {!isDone && (
            <button
              type="button"
              className="ob-save-exit"
              onClick={() => navigate('/')}
            >
              Save &amp; exit
            </button>
          )}
        </div>
      </header>

      <main className="ob-main">
        {isLoading ? (
          <div className="ob-loading">
            <span className="ob-loading__spinner" aria-hidden="true" />
            <span>Loading your setup…</span>
          </div>
        ) : loadError ? (
          <div className="ob-card">
            <div className="auth-alert auth-alert--error">{loadError}</div>
            <button type="button" className="fs-btn fs-btn--navy" onClick={loadData}>
              Try again
            </button>
          </div>
        ) : isDone ? (
          <div className="ob-card">
            <OnboardingSuccess
              fullName={profile?.personalInfo?.fullName || user?.fullName}
              purposes={purposes}
              onContinue={() =>
                navigate(
                  getDefaultAuthenticatedRoute({ onboardingCompleted: true, purposes }),
                  { replace: true }
                )
              }
            />
          </div>
        ) : (
          <>
            <OnboardingProgress activeSteps={activeSteps} currentStep={currentStep} />

            <div key={currentStep} className="ob-card">
              {currentStep === 'PERSONAL_INFO' && (
                <PersonalInfoStep
                  initialData={profile?.personalInfo}
                  onSave={handleSavePersonalInfo}
                  onAvatarChange={(url) =>
                    setProfile((prev) => ({
                      ...prev,
                      personalInfo: { ...prev?.personalInfo, profileImageUrl: url },
                    }))
                  }
                  submitLabel="Save and Continue"
                />
              )}

              {currentStep === 'PURPOSE_SELECTION' && (
                <PurposeSelectionStep
                  initialPurposes={purposes}
                  onSave={handleSavePurposes}
                  onBack={goBack}
                />
              )}

              {currentStep === 'LIFESTYLE_PREFERENCES' && (
                <LifestyleStep
                  initialData={lifestyle}
                  onSave={handleSaveLifestyle}
                  onSkip={handleSkipLifestyle}
                  onBack={goBack}
                />
              )}

              {currentStep === 'LOCATION_BUDGET' && (
                <LocationBudgetStep
                  initialData={discovery}
                  onSave={handleFinishWithDiscovery}
                  onSkip={handleSkipDiscoveryAndFinish}
                  onBack={goBack}
                  submitLabel="Finish Setup"
                  showFlatmateVisibility={purposes.includes('FIND_FLATMATE')}
                  visibilityChoice={visibilityChoice}
                  onVisibilityChoiceChange={setVisibilityChoice}
                  flatmateIntent={flatmateIntent}
                  onFlatmateIntentChange={setFlatmateIntent}
                  displayName={profile?.personalInfo?.fullName || user?.fullName || ''}
                  occupation={profile?.personalInfo?.occupation || ''}
                />
              )}
            </div>
          </>
        )}
      </main>
    </div>
  );
}
