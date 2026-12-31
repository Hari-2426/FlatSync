import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { ArrowLeft, ArrowRight, CheckCircle2, Save } from 'lucide-react';
import { useAppProfile } from '../../../context/AppProfileContext';
import { Button } from '../../../components/ui/Button';
import { Skeleton } from '../../../components/ui/Skeleton';
import { MOTION_EASE } from '../../../animations/motionConfig';
import { LISTING_STEPS, STEP_INDEX_BY_ID, stepEnumToId, stepIdToEnum } from '../constants/listingSteps';
import { getAllowedPricingBases, LISTING_IMAGE_LIMITS } from '../constants/listingOptions';
import {
  validateLocationStep,
  validatePricingStep,
  validatePropertyStep,
} from '../validators/listingValidators';
import { listingService } from '../services/listingService';
import { ListingStepper } from '../components/ListingStepper';
import { DraftSaveIndicator } from '../components/DraftSaveIndicator';
import { ListingSummary } from '../components/ListingSummary';
import { PublishListingModal } from '../components/PublishListingModal';
import { PropertyDetailsStep } from '../steps/PropertyDetailsStep';
import { LocationStep } from '../steps/LocationStep';
import { PricingStep } from '../steps/PricingStep';
import { AmenitiesStep } from '../steps/AmenitiesStep';
import { FlatmatePreferencesStep } from '../steps/FlatmatePreferencesStep';
import { PhotosStep } from '../steps/PhotosStep';
import { PreviewPublishStep } from '../steps/PreviewPublishStep';
import '../styles/listing.css';
import '../styles/listingPreview.css';

function buildEmptyProperty() {
  return {
    listingType: '',
    propertyType: '',
    listingTitle: '',
    bhkConfiguration: '',
    bedrooms: 1,
    bathrooms: 1,
    balconies: 0,
    builtUpArea: '',
    floorNumber: 0,
    totalFloors: 1,
    vacancies: 1,
    existingOccupants: 0,
    furnishingStatus: '',
    availableImmediately: true,
    availableFrom: '',
    description: '',
  };
}

function buildEmptyLocation() {
  return {
    country: 'India',
    state: '',
    city: '',
    locality: '',
    societyName: '',
    addressLine1: '',
    addressLine2: '',
    pinCode: '',
    landmark: '',
  };
}

function buildEmptyPricing() {
  return {
    pricingBasis: '',
    monthlyRent: '',
    securityDeposit: '',
    maintenanceCharges: '',
    brokerageCharges: '',
    electricityChargeType: 'INCLUDED',
    electricityAmount: '',
    waterChargeType: 'INCLUDED',
    waterAmount: '',
    otherCharges: '',
    negotiable: false,
    minimumStayMonths: '',
    noticePeriodDays: '',
  };
}

export function ListingWizardPage() {
  const { listingId: routeListingId } = useParams();
  const [searchParams, setSearchParams] = useSearchParams();
  const navigate = useNavigate();
  const { firstName } = useAppProfile();

  const [listingId, setListingId] = useState(routeListingId || null);
  const [draft, setDraft] = useState(null);
  const [amenitiesCatalog, setAmenitiesCatalog] = useState([]);
  const [isLoading, setIsLoading] = useState(Boolean(routeListingId));
  const [loadError, setLoadError] = useState('');

  // Editable step states
  const [property, setProperty] = useState(buildEmptyProperty);
  const [location, setLocation] = useState(buildEmptyLocation);
  const [pricing, setPricing] = useState(buildEmptyPricing);
  const [amenityCodes, setAmenityCodes] = useState([]);
  const [preferences, setPreferences] = useState({});
  const [images, setImages] = useState([]);
  const [termsConfirmed, setTermsConfirmed] = useState(false);

  // Stepper & auto-save state
  const rawStep = searchParams.get('step');
  const activeStepId = STEP_INDEX_BY_ID[rawStep] !== undefined ? rawStep : 'property';
  const activeIndex = STEP_INDEX_BY_ID[activeStepId];

  const [direction, setDirection] = useState(1);
  const [maxVisitedIndex, setMaxVisitedIndex] = useState(activeIndex);
  const [stepErrorsLocal, setStepErrorsLocal] = useState({});
  const [saveStatus, setSaveStatus] = useState('idle'); // idle | saving | saved | saved-now | error
  const [conflictError, setConflictError] = useState('');
  const [isDirty, setIsDirty] = useState(false);
  const [returnToPreview, setReturnToPreview] = useState(false);

  // Publish modal & success screen
  const [isPublishOpen, setIsPublishOpen] = useState(false);
  const [isPublishing, setIsPublishing] = useState(false);
  const [publishError, setPublishError] = useState('');
  const [publishedResult, setPublishedResult] = useState(null);

  const versionRef = useRef(0);
  const listingIdRef = useRef(routeListingId || null);
  const skipFetchIdRef = useRef(null);
  const createDraftPromiseRef = useRef(null);
  const autoSaveTimerRef = useRef(null);
  const saveQueueRef = useRef(Promise.resolve());
  const dirtyStepsRef = useRef(new Set());
  const savedAvailFromRef = useRef(null);
  const latestDataRef = useRef({
    property,
    location,
    pricing,
    amenityCodes,
    preferences,
    activeStepId,
  });

  latestDataRef.current = {
    property,
    location,
    pricing,
    amenityCodes,
    preferences,
    activeStepId,
  };

  const hydrateFromDraft = useCallback((d) => {
    setDraft(d);
    listingIdRef.current = d.listingId;
    setListingId(d.listingId);
    versionRef.current = d.revisionVersion ?? 0;
    savedAvailFromRef.current = d.availableFrom || null;

    setProperty({
      listingType: d.listingType || '',
      propertyType: d.propertyType || '',
      listingTitle: d.listingTitle || '',
      bhkConfiguration: d.bhkConfiguration || '',
      bedrooms: d.bedrooms ?? 1,
      bathrooms: d.bathrooms ?? 1,
      balconies: d.balconies ?? 0,
      builtUpArea: d.builtUpArea ?? '',
      floorNumber: d.floorNumber ?? 0,
      totalFloors: d.totalFloors ?? 1,
      vacancies: d.vacancies ?? 1,
      existingOccupants: d.existingOccupants ?? 0,
      furnishingStatus: d.furnishingStatus || '',
      availableImmediately: d.availableImmediately !== false,
      availableFrom: d.availableFrom || '',
      description: d.description || '',
    });

    setLocation({
      country: d.location?.country || 'India',
      state: d.location?.state || '',
      city: d.location?.city || '',
      locality: d.location?.locality || '',
      societyName: d.location?.societyName || '',
      addressLine1: d.location?.addressLine1 || '',
      addressLine2: d.location?.addressLine2 || '',
      pinCode: d.location?.pinCode || '',
      landmark: d.location?.landmark || '',
    });

    setPricing({
      pricingBasis: d.pricing?.pricingBasis || '',
      monthlyRent: d.pricing?.monthlyRent ?? '',
      securityDeposit: d.pricing?.securityDeposit ?? '',
      maintenanceCharges: d.pricing?.maintenanceCharges ?? '',
      brokerageCharges: d.pricing?.brokerageCharges ?? '',
      electricityChargeType: d.pricing?.electricityChargeType || 'INCLUDED',
      electricityAmount: d.pricing?.electricityAmount ?? '',
      waterChargeType: d.pricing?.waterChargeType || 'INCLUDED',
      waterAmount: d.pricing?.waterAmount ?? '',
      otherCharges: d.pricing?.otherCharges ?? '',
      negotiable: Boolean(d.pricing?.negotiable),
      minimumStayMonths: d.pricing?.minimumStayMonths ?? '',
      noticePeriodDays: d.pricing?.noticePeriodDays ?? '',
    });

    setAmenityCodes(d.amenityCodes || []);
    setPreferences(d.preferences || {});
    setImages(d.images || []);
    setTermsConfirmed(Boolean(d.termsConfirmed));

    const lastIdx = STEP_INDEX_BY_ID[stepEnumToId(d.lastVisitedStep)] ?? 0;
    setMaxVisitedIndex((prev) => Math.max(prev, lastIdx));
  }, []);

  // Load amenity catalog once
  useEffect(() => {
    listingService.getAmenitiesCatalog().then(setAmenitiesCatalog).catch(() => {});
  }, []);

  // Load existing listing draft when editing
  useEffect(() => {
    if (!routeListingId) {
      // Returning to /listings/new resets local wizard state cleanly
      if (listingIdRef.current) {
        clearTimeout(autoSaveTimerRef.current);
        dirtyStepsRef.current.clear();
        listingIdRef.current = null;
        skipFetchIdRef.current = null;
        versionRef.current = 0;
        savedAvailFromRef.current = null;
        setListingId(null);
        setDraft(null);
        setProperty(buildEmptyProperty());
        setLocation(buildEmptyLocation());
        setPricing(buildEmptyPricing());
        setAmenityCodes([]);
        setPreferences({});
        setImages([]);
        setTermsConfirmed(false);
        setIsDirty(false);
        setSaveStatus('idle');
        setStepErrorsLocal({});
        setConflictError('');
        setMaxVisitedIndex(0);
      }
      setIsLoading(false);
      return;
    }

    // Do not immediately re-fetch & overwrite local state right after creating a new draft
    if (routeListingId === skipFetchIdRef.current) {
      skipFetchIdRef.current = null;
      listingIdRef.current = routeListingId;
      setIsLoading(false);
      return;
    }

    let cancelled = false;
    setIsLoading(true);
    setLoadError('');
    listingService
      .getDraft(routeListingId)
      .then((d) => {
        if (cancelled) return;
        hydrateFromDraft(d);
        if (!searchParams.get('step')) {
          setSearchParams({ step: stepEnumToId(d.lastVisitedStep) }, { replace: true });
        }
      })
      .catch((err) => {
        if (!cancelled) setLoadError(err.message || 'Could not load listing draft.');
      })
      .finally(() => {
        if (!cancelled) setIsLoading(false);
      });
    return () => {
      cancelled = true;
    };
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [routeListingId, hydrateFromDraft]);

  // Warn before closing/refreshing with unsaved changes
  useEffect(() => {
    if (!isDirty) return undefined;
    const onBeforeUnload = (e) => {
      e.preventDefault();
      e.returnValue = '';
    };
    window.addEventListener('beforeunload', onBeforeUnload);
    return () => window.removeEventListener('beforeunload', onBeforeUnload);
  }, [isDirty]);

  // Single-flight draft creation on first meaningful change or Continue
  const ensureDraftExists = useCallback(async () => {
    if (listingIdRef.current) return listingIdRef.current;
    if (createDraftPromiseRef.current) return createDraftPromiseRef.current;

    const snapshot = latestDataRef.current;
    createDraftPromiseRef.current = listingService
      .createDraft({
        listingTitle: snapshot.property.listingTitle || null,
        listingType: snapshot.property.listingType || null,
        city: snapshot.location.city || null,
        lastVisitedStep: stepIdToEnum(snapshot.activeStepId),
      })
      .then((created) => {
        listingIdRef.current = created.listingId;
        skipFetchIdRef.current = created.listingId;
        versionRef.current = created.revisionVersion ?? 0;
        setListingId(created.listingId);
        setDraft(created);
        navigate(`/listings/${created.listingId}/edit?step=${latestDataRef.current.activeStepId}`, {
          replace: true,
        });
        return created.listingId;
      })
      .finally(() => {
        createDraftPromiseRef.current = null;
      });

    return createDraftPromiseRef.current;
  }, [navigate]);

  const toNumOrNull = (v) => (v === '' || v === null || v === undefined ? null : Number(v));

  // Serialized save for a specific step (always reads latest values via ref)
  const persistStep = useCallback(
    async (stepId) => {
      const targetId = await ensureDraftExists();
      const ver = versionRef.current;
      const snap = latestDataRef.current;

      let updated;
      if (stepId === 'property') {
        const prop = snap.property;
        updated = await listingService.saveProperty(targetId, {
          version: ver,
          listingType: prop.listingType || null,
          propertyType: prop.propertyType || null,
          listingTitle: prop.listingTitle || null,
          bhkConfiguration: prop.bhkConfiguration || null,
          bedrooms: toNumOrNull(prop.bedrooms),
          bathrooms: toNumOrNull(prop.bathrooms),
          balconies: toNumOrNull(prop.balconies),
          builtUpArea: toNumOrNull(prop.builtUpArea),
          floorNumber: toNumOrNull(prop.floorNumber),
          totalFloors: toNumOrNull(prop.totalFloors),
          vacancies: toNumOrNull(prop.vacancies),
          existingOccupants: toNumOrNull(prop.existingOccupants),
          furnishingStatus: prop.furnishingStatus || null,
          availableImmediately: Boolean(prop.availableImmediately),
          availableFrom: prop.availableImmediately ? null : prop.availableFrom || null,
          description: prop.description || null,
        });
      } else if (stepId === 'location') {
        const loc = snap.location;
        updated = await listingService.saveLocation(targetId, {
          version: ver,
          country: loc.country || 'India',
          state: loc.state || null,
          city: loc.city || null,
          locality: loc.locality || null,
          societyName: loc.societyName || null,
          addressLine1: loc.addressLine1 || null,
          addressLine2: loc.addressLine2 || null,
          pinCode: loc.pinCode || null,
          landmark: loc.landmark || null,
        });
      } else if (stepId === 'pricing') {
        const pr = snap.pricing;
        updated = await listingService.savePricing(targetId, {
          version: ver,
          pricingBasis: pr.pricingBasis || null,
          monthlyRent: toNumOrNull(pr.monthlyRent),
          securityDeposit: toNumOrNull(pr.securityDeposit),
          maintenanceCharges: toNumOrNull(pr.maintenanceCharges),
          brokerageCharges: toNumOrNull(pr.brokerageCharges),
          electricityChargeType: pr.electricityChargeType || 'INCLUDED',
          electricityAmount: pr.electricityChargeType === 'FIXED' ? toNumOrNull(pr.electricityAmount) : null,
          waterChargeType: pr.waterChargeType || 'INCLUDED',
          waterAmount: pr.waterChargeType === 'FIXED' ? toNumOrNull(pr.waterAmount) : null,
          otherCharges: toNumOrNull(pr.otherCharges),
          negotiable: Boolean(pr.negotiable),
          minimumStayMonths: toNumOrNull(pr.minimumStayMonths),
          noticePeriodDays: toNumOrNull(pr.noticePeriodDays),
        });
      } else if (stepId === 'amenities') {
        updated = await listingService.saveAmenities(targetId, {
          version: ver,
          amenityCodes: snap.amenityCodes,
        });
      } else if (stepId === 'preferences') {
        updated = await listingService.savePreferences(targetId, {
          version: ver,
          ...snap.preferences,
        });
      } else {
        return null;
      }

      if (updated) {
        versionRef.current = updated.revisionVersion ?? versionRef.current;
        setDraft(updated);
      }
      return updated;
    },
    [ensureDraftExists]
  );

  const flushPendingSaves = useCallback(() => {
    clearTimeout(autoSaveTimerRef.current);
    const stepsToSave = Array.from(dirtyStepsRef.current);
    if (stepsToSave.length === 0) return saveQueueRef.current;

    saveQueueRef.current = saveQueueRef.current
      .catch(() => {})
      .then(async () => {
        setSaveStatus('saving');
        setConflictError('');
        try {
          for (const step of stepsToSave) {
            // eslint-disable-next-line no-await-in-loop
            await persistStep(step);
            dirtyStepsRef.current.delete(step);
          }
          setIsDirty(dirtyStepsRef.current.size > 0);
          setSaveStatus('saved-now');
        } catch (err) {
          if (err.status === 409) {
            setConflictError(err.message || 'This draft was updated in another tab. Reload to sync.');
          }
          setSaveStatus('error');
          throw err;
        }
      });

    return saveQueueRef.current;
  }, [persistStep]);

  const scheduleAutoSave = useCallback(
    (stepId) => {
      dirtyStepsRef.current.add(stepId);
      setIsDirty(true);
      setSaveStatus('saving');
      clearTimeout(autoSaveTimerRef.current);
      autoSaveTimerRef.current = setTimeout(() => {
        flushPendingSaves().catch(() => {});
      }, 950);
    },
    [flushPendingSaves]
  );

  useEffect(() => () => clearTimeout(autoSaveTimerRef.current), []);

  // Patch helpers (sync latestDataRef immediately so queued auto-saves never read stale state)
  const patchProperty = (patch) => {
    const next = { ...latestDataRef.current.property, ...patch };
    latestDataRef.current.property = next;
    setProperty(next);

    if (patch.listingType) {
      const allowed = getAllowedPricingBases(patch.listingType);
      if (!allowed.includes(latestDataRef.current.pricing.pricingBasis)) {
        const nextPricing = { ...latestDataRef.current.pricing, pricingBasis: allowed[0] };
        latestDataRef.current.pricing = nextPricing;
        setPricing(nextPricing);
        scheduleAutoSave('pricing');
      }
    }
    setStepErrorsLocal({});
    scheduleAutoSave('property');
  };

  const patchLocation = (patch) => {
    const next = { ...latestDataRef.current.location, ...patch };
    latestDataRef.current.location = next;
    setLocation(next);
    setStepErrorsLocal({});
    scheduleAutoSave('location');
  };

  const patchPricing = (patch) => {
    const next = { ...latestDataRef.current.pricing, ...patch };
    latestDataRef.current.pricing = next;
    setPricing(next);
    setStepErrorsLocal({});
    scheduleAutoSave('pricing');
  };

  const patchAmenities = (nextCodes) => {
    latestDataRef.current.amenityCodes = nextCodes;
    setAmenityCodes(nextCodes);
    scheduleAutoSave('amenities');
  };

  const patchPreferences = (patch) => {
    const next = { ...latestDataRef.current.preferences, ...patch };
    latestDataRef.current.preferences = next;
    setPreferences(next);
    scheduleAutoSave('preferences');
  };

  const goToStep = async (nextStepId) => {
    const nextIdx = STEP_INDEX_BY_ID[nextStepId];
    if (nextIdx === undefined || nextIdx === activeIndex) return;
    latestDataRef.current.activeStepId = nextStepId;
    setDirection(nextIdx > activeIndex ? 1 : -1);
    setMaxVisitedIndex((prev) => Math.max(prev, nextIdx));
    setSearchParams({ step: nextStepId });
    window.scrollTo({ top: 0, behavior: 'smooth' });

    const currentId = listingIdRef.current;
    if (currentId) {
      listingService
        .updateProgress(currentId, stepIdToEnum(nextStepId), versionRef.current)
        .then((u) => {
          if (u) {
            versionRef.current = u.revisionVersion ?? versionRef.current;
            setDraft(u);
          }
        })
        .catch(() => {});
    }
  };

  const validateCurrentStep = () => {
    if (activeStepId === 'property') {
      const errs = validatePropertyStep(property, savedAvailFromRef.current);
      setStepErrorsLocal(errs);
      return Object.keys(errs).length === 0;
    }
    if (activeStepId === 'location') {
      const errs = validateLocationStep(location);
      setStepErrorsLocal(errs);
      return Object.keys(errs).length === 0;
    }
    if (activeStepId === 'pricing') {
      const errs = validatePricingStep(pricing);
      setStepErrorsLocal(errs);
      return Object.keys(errs).length === 0;
    }
    if (activeStepId === 'photos') {
      if (images.length < LISTING_IMAGE_LIMITS.minForPublish) {
        setStepErrorsLocal({ photos: `Upload at least ${LISTING_IMAGE_LIMITS.minForPublish} photos before continuing.` });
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
      await flushPendingSaves();
    } catch {
      return;
    }
    if (returnToPreview) {
      setReturnToPreview(false);
      await goToStep('preview');
      return;
    }
    const nextStep = LISTING_STEPS[activeIndex + 1];
    if (nextStep) {
      await goToStep(nextStep.id);
    }
  };

  const handleBack = async () => {
    try {
      await flushPendingSaves();
    } catch {
      // Allow navigating backward even if save failed transiently? Keep user informed
    }
    const prevStep = LISTING_STEPS[activeIndex - 1];
    if (prevStep) {
      await goToStep(prevStep.id);
    }
  };

  const handleSaveAndExit = async () => {
    try {
      await flushPendingSaves();
      navigate('/listings');
    } catch {
      // Keep user on page when save fails so edits aren't silently lost
    }
  };

  const handleEditFromPreview = async (targetStepId) => {
    setReturnToPreview(true);
    await goToStep(targetStepId);
  };

  const handleConfirmPublish = async () => {
    const targetId = listingIdRef.current;
    if (isPublishing || !targetId) return;
    setIsPublishing(true);
    setPublishError('');
    try {
      await flushPendingSaves();
      const result = await listingService.publish(targetId, {
        version: versionRef.current,
        termsConfirmed,
      });
      setIsPublishOpen(false);
      setIsDirty(false);
      setPublishedResult(result);
    } catch (err) {
      setPublishError(err.message || 'Could not publish listing. Please check required fields.');
    } finally {
      setIsPublishing(false);
    }
  };

  const mergedAmenities = useMemo(() => {
    const map = new Map(amenitiesCatalog.map((a) => [a.code, a]));
    return amenityCodes.map((c) => map.get(c)).filter(Boolean);
  }, [amenitiesCatalog, amenityCodes]);

  if (isLoading) {
    return (
      <div className="ls-page">
        <Skeleton width="220px" height={34} />
        <Skeleton width="100%" height={78} radius="14px" />
        <Skeleton width="100%" height={360} radius="16px" />
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="ls-form-surface" role="alert">
        <h2 className="ls-step-heading">Could not load listing</h2>
        <p className="ls-step-desc" style={{ margin: '8px 0 16px' }}>{loadError}</p>
        <Button variant="primary" size="sm" onClick={() => navigate('/listings')}>
          Back to My Listings
        </Button>
      </div>
    );
  }

  if (publishedResult) {
    return (
      <div className="lp-success">
        <motion.div
          className="lp-success__icon"
          initial={{ scale: 0.7, opacity: 0 }}
          animate={{ scale: 1, opacity: 1 }}
          transition={{ duration: 0.35, ease: MOTION_EASE }}
        >
          <CheckCircle2 size={34} strokeWidth={2} />
        </motion.div>
        <h1 className="lp-success__title">
          {publishedResult.updatedExistingListing ? 'Listing updated!' : 'Your flat is now listed!'}
        </h1>
        <p className="lp-success__desc">
          {publishedResult.updatedExistingListing
            ? 'Your revised property details are now active.'
            : 'Your property listing has been published successfully and is ready for discovery.'}
        </p>
        <div className="lp-success__actions">
          <Button variant="primary" onClick={() => navigate(`/listings/${publishedResult.listingId}/preview`)}>
            View Listing
          </Button>
          <Button variant="secondary" onClick={() => navigate('/listings')}>
            Go to My Listings
          </Button>
          <Button
            variant="ghost"
            onClick={() => {
              setPublishedResult(null);
              setListingId(null);
              setDraft(null);
              setProperty(buildEmptyProperty());
              setLocation(buildEmptyLocation());
              setPricing(buildEmptyPricing());
              setAmenityCodes([]);
              setPreferences({});
              setImages([]);
              setTermsConfirmed(false);
              navigate('/listings/new');
            }}
          >
            List Another Flat
          </Button>
        </div>
      </div>
    );
  }

  const readyToPublish = Boolean(draft?.completion?.readyToPublish) && termsConfirmed;

  return (
    <div className="ls-page">
      <header className="ls-header">
        <div>
          <h1 className="ls-header__title">
            {draft?.editingPublishedRevision ? 'Edit Published Listing' : 'List a Flat'}
          </h1>
          <p className="ls-header__subtitle">
            {draft?.editingPublishedRevision
              ? 'Changes stay in a private draft revision until you publish.'
              : 'Share your space and find the right people to live with.'}
          </p>
        </div>

        <div className="ls-header__right">
          <DraftSaveIndicator
            status={saveStatus}
            onRetry={() => flushPendingSaves().catch(() => {})}
          />
          <Button variant="secondary" size="sm" onClick={handleSaveAndExit}>
            <Save size={14} />
            <span>Save &amp; Exit</span>
          </Button>
        </div>
      </header>

      {conflictError && (
        <div className="pf-notice-banner pf-notice-banner--error" role="alert">
          <span>{conflictError}</span>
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
        activeStepId={activeStepId}
        stepCompletion={draft?.completion?.stepCompletion || {}}
        stepErrors={draft?.completion?.stepErrors || {}}
        maxVisitedIndex={maxVisitedIndex}
        onSelectStep={goToStep}
      />

      <div className={activeStepId === 'preview' ? '' : 'ls-body'}>
        <div className="ls-form-surface">
          <AnimatePresence mode="wait" initial={false}>
            <motion.div
              key={activeStepId}
              initial={{ opacity: 0, x: direction * 16 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: direction * -16 }}
              transition={{ duration: 0.24, ease: MOTION_EASE }}
            >
              {activeStepId === 'property' && (
                <PropertyDetailsStep data={property} errors={stepErrorsLocal} onChange={patchProperty} />
              )}
              {activeStepId === 'location' && (
                <LocationStep data={location} errors={stepErrorsLocal} onChange={patchLocation} />
              )}
              {activeStepId === 'pricing' && (
                <PricingStep
                  listingType={property.listingType}
                  data={pricing}
                  errors={stepErrorsLocal}
                  onChange={patchPricing}
                />
              )}
              {activeStepId === 'amenities' && (
                <AmenitiesStep
                  catalog={amenitiesCatalog}
                  selectedCodes={amenityCodes}
                  onChange={patchAmenities}
                />
              )}
              {activeStepId === 'preferences' && (
                <FlatmatePreferencesStep data={preferences} onChange={patchPreferences} />
              )}
              {activeStepId === 'photos' && (
                <PhotosStep
                  listingId={listingId}
                  ensureDraftExists={ensureDraftExists}
                  images={images}
                  onImagesChange={(updater) => {
                    setImages((prev) => {
                      const next = typeof updater === 'function' ? updater(prev) : updater;
                      return next;
                    });
                    if (listingIdRef.current) {
                      listingService.getDraft(listingIdRef.current).then((d) => {
                        setDraft(d);
                        versionRef.current = d.revisionVersion ?? versionRef.current;
                      }).catch(() => {});
                    }
                  }}
                  error={stepErrorsLocal.photos}
                />
              )}
              {activeStepId === 'preview' && (
                <PreviewPublishStep
                  draft={{
                    ...draft,
                    ...property,
                    location,
                    pricing,
                    amenities: mergedAmenities,
                    preferences,
                    images,
                  }}
                  publisherFirstName={firstName}
                  termsConfirmed={termsConfirmed}
                  onToggleTerms={setTermsConfirmed}
                  onEditStep={handleEditFromPreview}
                />
              )}
            </motion.div>
          </AnimatePresence>
        </div>

        {activeStepId !== 'preview' && (
          <ListingSummary
            property={property}
            location={location}
            pricing={pricing}
            images={images}
            completion={draft?.completion}
          />
        )}
      </div>

      {/* Sticky Bottom Action Bar */}
      <div className="ls-action-bar">
        <div className="ls-action-bar__inner">
          <Button
            variant="secondary"
            disabled={activeIndex === 0}
            onClick={handleBack}
          >
            <ArrowLeft size={15} />
            <span>Back</span>
          </Button>

          <div className="ls-action-bar__right">
            {activeStepId === 'preview' ? (
              <>
                <Button variant="secondary" onClick={handleSaveAndExit}>
                  Save as Draft
                </Button>
                <Button
                  variant="primary"
                  disabled={!readyToPublish}
                  onClick={() => {
                    setPublishError('');
                    setIsPublishOpen(true);
                  }}
                >
                  <span>Publish Listing</span>
                  <ArrowRight size={15} />
                </Button>
              </>
            ) : (
              <Button variant="primary" onClick={handleContinue}>
                <span>{returnToPreview ? 'Save & Return to Preview' : 'Continue'}</span>
                <ArrowRight size={15} />
              </Button>
            )}
          </div>
        </div>
      </div>

      <PublishListingModal
        isOpen={isPublishOpen}
        isUpdatingPublished={Boolean(draft?.editingPublishedRevision)}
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
