import { ArrowLeft, ArrowRight } from 'lucide-react';
import { Button } from '../../../components/ui/Button';

/**
 * Navigation footer rendered INSIDE the single white form card
 * (replaces the oversized full-width sticky bottom bar).
 */
export function ListingNavigation({
  canGoBack = true,
  isLastStep = false,
  showSkip = false,
  returnToReview = false,
  publishDisabled = false,
  isPublishing = false,
  onBack,
  onSkip,
  onContinue,
  onSaveDraft,
  onPublish,
}) {
  return (
    <div className="lsw-nav">
      <div className="lsw-nav__left">
        {canGoBack ? (
          <Button variant="secondary" onClick={onBack}>
            <ArrowLeft size={15} />
            <span>Back</span>
          </Button>
        ) : (
          <span />
        )}
      </div>

      <div className="lsw-nav__right">
        {showSkip && !isLastStep && (
          <Button variant="ghost" onClick={onSkip}>
            Skip for now
          </Button>
        )}

        {isLastStep ? (
          <>
            <Button variant="secondary" onClick={onSaveDraft}>
              Save as Draft
            </Button>
            <Button variant="primary" disabled={publishDisabled || isPublishing} onClick={onPublish}>
              <span>{isPublishing ? 'Publishing…' : 'Publish Listing'}</span>
              {!isPublishing && <ArrowRight size={15} />}
            </Button>
          </>
        ) : (
          <Button variant="primary" onClick={onContinue}>
            <span>{returnToReview ? 'Return to review' : 'Continue'}</span>
            <ArrowRight size={15} />
          </Button>
        )}
      </div>
    </div>
  );
}
