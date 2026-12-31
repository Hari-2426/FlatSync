import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { useAppProfile } from '../../../context/AppProfileContext';
import { Button } from '../../../components/ui/Button';
import { Skeleton } from '../../../components/ui/Skeleton';
import { MOTION_EASE } from '../../../animations/motionConfig';
import { LISTING_IMAGE_LIMITS } from '../constants/listingOptions';
import { LISTING_STEPS, STEP_INDEX_BY_ID } from '../constants/listingSteps';
import { validateLocationRentStep, validateSpaceStep } from '../validators/listingValidators';
import { listingService } from '../services/listingService';
import { getDefaultAuthenticatedRoute } from '../../../utils/getDefaultAuthenticatedRoute';
import { useListingDraft } from '../hooks/useListingDraft';
import { ListingHeader } from '../components/ListingHeader';
import { ListingStepper } from '../components/ListingStepper';
import { ListingNavigation } from '../components/ListingNavigation';
import { PublishListingModal } from '../components/PublishListingModal';
import { SpaceStep } from '../steps/SpaceStep';
import { LocationRentStep } from '../steps/LocationRentStep';
import { FeaturesStep } from '../steps/FeaturesStep';
import { PhotosStep } from '../steps/PhotosStep';
import { ReviewStep } from '../steps/ReviewStep';
import { ListingSuccessPage } from './ListingSuccessPage';
import '../styles/listing.css';
import '../styles/listingPreview.css';

export function CreateListingPage() {
  const navigate = useNavigate();
  const { firstName } = useAppProfile();
  const wizard = useListingDraft();

  const [direction, setDirection] = useState(1);
  const [stepErrorsLocal, setStepErrorsLocal] = useState({});
  const [returnToReview, setReturnToReview] = useState(false);
  const [isExiting, setIsExiting] = useState(false);

  const [isPublishOpen, setIsPublishOpen] = useState(false);
  const [isPublishing, setIsPublishing] = useState(false);
  const [publishError, setPublishError] = useState('');
  const [publishedResult, setPublishedResult] = useState(null);

  const mergedAmenities = useMemo(() => {
    const map = new Map(wizard.amenitiesCatalog.map((a) => [a.code, a]));
    return wizard.amenityCodes.map((c) => map.get(c)).filter(Boolean);
  }, [wizard.amenitiesCatalog, wizard.amenityCodes]);

  const goToStep = (nextStepId) => {
    const nextIdx = STEP_INDEX_BY_ID[nextStepId];
    if (nextIdx === undefined || nextIdx === wizard.activeIndex) return;
    wizard.latestRef.current.activeStepId = nextStepId;
    setDirection(nextIdx > wizard.activeIndex ? 1 : -1);
    wizard.setMaxVisitedIndex((prev) => Math.max(prev, nextIdx));
    wizard.setSearchParams({ step: nextStepId });
    setStepErrorsLocal({});
    wizard.persistProgress(nextStepId);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const validateCurrentStep = () => {
    if (wizard.activeStepId === 'space') {
      const errs = validateSpaceStep(wizard.property, wizard.savedAvailFromRef.current);
      setStepErrorsLocal(errs);
      return Object.keys(errs).length === 0;
    }
    if (wizard.activeStepId === 'location-rent') {
      const errs = validateLocationRentStep(wizard.location, wizard.pricing);
      setStepErrorsLocal(errs);
      return Object.keys(errs).length === 0;
    }
    if (wizard.activeStepId === 'photos') {
      if (wizard.images.length < LISTING_IMAGE_LIMITS.minForPublish) {
        setStepErrorsLocal({
          photos: `Upload at least ${LISTING_IMAGE_LIMITS.minForPublish} photos before continuing.`,
        });
        return false;
      }
      setStepErrorsLocal({});
      return true;
    }
    setStepErrorsLocal({});
    return true;
  };

  const handleContinue = async () => {
    if (!validateCurrentStep()) return;
    try {
      await wizard.autoSave.flushPendingSaves();
    } catch {
      return;
    }
    if (returnToReview) {
      setReturnToReview(false);
      goToStep('review');
      return;
    }
    const nextStep = LISTING_STEPS[wizard.activeIndex + 1];
    if (nextStep) goToStep(nextStep.id);
  };

  const handleSkip = async () => {
    try {
      await wizard.autoSave.flushPendingSaves();
    } catch {
      // Allow skipping optional step if transient save fails
    }
    if (returnToReview) {
      setReturnToReview(false);
      goToStep('review');
      return;
    }
    const nextStep = LISTING_STEPS[wizard.activeIndex + 1];
    if (nextStep) goToStep(nextStep.id);
  };

  const handleBack = async () => {
    try {
      await wizard.autoSave.flushPendingSaves();
    } catch {
      // Keep user able to move back
    }
    const prevStep = LISTING_STEPS[wizard.activeIndex - 1];
    if (prevStep) goToStep(prevStep.id);
  };

  const handleSaveAndExit = async () => {
    setIsExiting(true);
    try {
      await wizard.autoSave.flushPendingSaves();
      navigate('/listings');
    } catch {
      // Stay on page when save fails so edits aren't silently lost
    } finally {
      setIsExiting(false);
    }
  };

  const handleEditFromReview = (targetStepId) => {
    setReturnToReview(true);
    goToStep(targetStepId);
  };

  const handleConfirmPublish = async () => {
    const targetId = wizard.listingIdRef.current;
    if (isPublishing || !targetId) return;
    setIsPublishing(true);
    setPublishError('');
    try {
      await wizard.autoSave.flushPendingSaves();
      const result = await listingService.publish(targetId, {
        version: wizard.versionRef.current,
        termsConfirmed: wizard.termsConfirmed,
      });
      setIsPublishOpen(false);
      wizard.autoSave.resetAutoSave();
      setPublishedResult(result);
    } catch (err) {
      setPublishError(err.message || 'Could not publish listing. Please check required details.');
    } finally {
      setIsPublishing(false);
    }
  };

  if (wizard.isLoading) {
    return (
      <div className="lsw-shell">
        <Skeleton width="180px" height={32} />
        <Skeleton width="100%" height={44} radius="10px" />
        <Skeleton width="100%" height={360} radius="16px" />
      </div>
    );
  }

  if (wizard.loadError) {
    return (
      <div className="lsw-shell">
        <div className="lsw-card" role="alert">
          <h2 className="lsw-step__heading">Could not load listing</h2>
          <p className="lsw-muted" style={{ margin: '8px 0 18px' }}>{wizard.loadError}</p>
          <Button variant="primary" size="sm" onClick={() => navigate('/listings')}>
            Back to My Listings
          </Button>
        </div>
      </div>
    );
  }

  if (publishedResult) {
    return (
      <ListingSuccessPage
        listingId={publishedResult.listingId}
        isUpdate={publishedResult.updatedExistingListing}
        onViewListing={(id) => navigate(`/listings/${id}/preview`)}
        onMyListings={() => navigate('/listings')}
        onDashboard={() => navigate(getDefaultAuthenticatedRoute({ onboardingCompleted: true }))}
      />
    );
  }

  const readyToPublish = Boolean(wizard.draft?.completion?.readyToPublish) && wizard.termsConfirmed;

  return (
    <div className="lsw-shell">
      <ListingHeader
        title={wizard.draft?.editingPublishedRevision ? 'Edit listing' : 'List a flat'}
        saveStatus={wizard.autoSave.saveStatus}
        onRetrySave={() => wizard.autoSave.flushPendingSaves().catch(() => {})}
        onSaveAndExit={handleSaveAndExit}
        isExiting={isExiting}
      />

      {wizard.autoSave.conflictError && (
        <div className="pf-notice-banner pf-notice-banner--error" role="alert">
          <span>{wizard.autoSave.conflictError}</span>
          <button
            type="button"
            className="ls-save-retry"
            style={{ marginLeft: 'auto' }}
            onClick={() => window.location.reload()}
          >
            Reload latest
          </button>
        </div>
      )}

      <ListingStepper
        activeStepId={wizard.activeStepId}
        stepCompletion={wizard.draft?.completion?.stepCompletion || {}}
        stepErrors={wizard.draft?.completion?.stepErrors || {}}
        maxVisitedIndex={wizard.maxVisitedIndex}
        onSelectStep={goToStep}
      />

      {/* Single centered white card containing form + navigation */}
      <div className="lsw-card">
        <AnimatePresence mode="wait" initial={false}>
          <motion.div
            key={wizard.activeStepId}
            initial={{ opacity: 0, x: direction * 16 }}
            animate={{ opacity: 1, x: 0 }}
            exit={{ opacity: 0, x: direction * -16 }}
            transition={{ duration: 0.25, ease: MOTION_EASE }}
          >
            {wizard.activeStepId === 'space' && (
              <SpaceStep
                data={wizard.property}
                errors={stepErrorsLocal}
                onChange={(patch) => {
                  setStepErrorsLocal({});
                  wizard.patchProperty(patch);
                }}
              />
            )}

            {wizard.activeStepId === 'location-rent' && (
              <LocationRentStep
                listingType={wizard.property.listingType}
                location={wizard.location}
                pricing={wizard.pricing}
                errors={stepErrorsLocal}
                onLocationChange={(patch) => {
                  setStepErrorsLocal({});
                  wizard.patchLocation(patch);
                }}
                onPricingChange={(patch) => {
                  setStepErrorsLocal({});
                  wizard.patchPricing(patch);
                }}
              />
            )}

            {wizard.activeStepId === 'features' && (
              <FeaturesStep
                listingType={wizard.property.listingType}
                catalog={wizard.amenitiesCatalog}
                amenityCodes={wizard.amenityCodes}
                preferences={wizard.preferences}
                onAmenitiesChange={wizard.patchAmenities}
                onPreferencesChange={wizard.patchPreferences}
              />
            )}

            {wizard.activeStepId === 'photos' && (
              <PhotosStep
                listingId={wizard.listingId}
                ensureDraftExists={wizard.ensureDraftExists}
                images={wizard.images}
                onImagesChange={(updater) => {
                  wizard.setImages((prev) => (typeof updater === 'function' ? updater(prev) : updater));
                  wizard.refreshDraftMeta();
                }}
                error={stepErrorsLocal.photos}
              />
            )}

            {wizard.activeStepId === 'review' && (
              <ReviewStep
                draft={{
                  ...wizard.draft,
                  ...wizard.property,
                  location: wizard.location,
                  pricing: wizard.pricing,
                  amenities: mergedAmenities,
                  preferences: wizard.preferences,
                  images: wizard.images,
                }}
                publisherFirstName={firstName}
                termsConfirmed={wizard.termsConfirmed}
                onToggleTerms={wizard.setTermsConfirmed}
                onTitleChange={(val) => wizard.patchProperty({ listingTitle: val })}
                onEditStep={handleEditFromReview}
              />
            )}
          </motion.div>
        </AnimatePresence>

        <ListingNavigation
          canGoBack={wizard.activeIndex > 0}
          isLastStep={wizard.activeStepId === 'review'}
          showSkip={wizard.activeStepId === 'features'}
          returnToReview={returnToReview}
          publishDisabled={!readyToPublish}
          isPublishing={isPublishing}
          onBack={handleBack}
          onSkip={handleSkip}
          onContinue={handleContinue}
          onSaveDraft={handleSaveAndExit}
          onPublish={() => {
            setPublishError('');
            setIsPublishOpen(true);
          }}
        />
      </div>

      <PublishListingModal
        isOpen={isPublishOpen}
        isUpdatingPublished={Boolean(wizard.draft?.editingPublishedRevision)}
        isPublishing={isPublishing}
        error={publishError}
        onCancel={() => {
          if (!isPublishing) setIsPublishOpen(false);
        }}
        onConfirm={handleConfirmPublish}
      />
    </div>
  );
}
