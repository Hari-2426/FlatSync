import { motion } from 'framer-motion';
import { FlatmateCard } from './FlatmateCard';
import { FlatmateCardSkeleton } from './FlatmateSkeleton';

export function FlatmateGrid({
  items = [],
  isLoading = false,
  onOpen,
  onOpenCompatibility,
  onConnectionChange,
}) {
  if (isLoading && items.length === 0) {
    return (
      <div className="fm-grid" aria-busy="true" aria-label="Loading flatmates">
        {Array.from({ length: 6 }).map((_, i) => (
          <FlatmateCardSkeleton key={i} />
        ))}
      </div>
    );
  }

  return (
    <div className="fm-grid">
      {items.map((profile, idx) => (
        <motion.div
          key={profile.profileId}
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.34, delay: Math.min(idx, 5) * 0.045, ease: [0.22, 1, 0.36, 1] }}
        >
          <FlatmateCard
            profile={profile}
            onOpen={onOpen}
            onOpenCompatibility={onOpenCompatibility}
            onConnectionChange={onConnectionChange}
          />
        </motion.div>
      ))}
      {isLoading &&
        items.length > 0 &&
        Array.from({ length: 3 }).map((_, i) => <FlatmateCardSkeleton key={`more-${i}`} />)}
    </div>
  );
}
