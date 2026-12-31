import { CheckCircle2 } from 'lucide-react';
import { motion } from 'framer-motion';
import { Button } from '../../../components/ui/Button';
import { MOTION_EASE } from '../../../animations/motionConfig';
import { FEATURE_FLAGS } from '../../../config/featureFlags';

export function ListingSuccessPage({
  listingId,
  isUpdate = false,
  onViewListing,
  onMyListings,
  onDashboard,
}) {
  return (
    <div className="lsw-shell">
      <div className="lp-success">
        <motion.div
          className="lp-success__icon"
          initial={{ scale: 0.72, opacity: 0 }}
          animate={{ scale: 1, opacity: 1 }}
          transition={{ duration: 0.32, ease: MOTION_EASE }}
        >
          <CheckCircle2 size={34} strokeWidth={2} />
        </motion.div>
        <h1 className="lp-success__title">
          {isUpdate ? 'Listing updated!' : 'Your listing is live!'}
        </h1>
        <p className="lp-success__desc">
          {isUpdate
            ? 'Your updated details are now active.'
            : 'Your property is published and ready for people to discover.'}
        </p>
        <div className="lp-success__actions">
          <Button variant="primary" onClick={() => onViewListing(listingId)}>
            View Listing
          </Button>
          <Button variant="secondary" onClick={onMyListings}>
            My Listings
          </Button>
          {FEATURE_FLAGS.DASHBOARD_ENABLED && onDashboard && (
            <Button variant="ghost" onClick={onDashboard}>
              Go to Dashboard
            </Button>
          )}
        </div>
      </div>
    </div>
  );
}
