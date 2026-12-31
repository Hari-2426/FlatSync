import { PropertyCard } from './PropertyCard';
import { PropertyCardSkeleton } from './PropertyCardSkeleton';

export function PropertyGrid({
  items = [],
  isLoading = false,
  skeletonCount = 6,
  onOpenProperty,
}) {
  if (isLoading && items.length === 0) {
    return (
      <div className="fd-grid" aria-busy="true" aria-label="Loading flats">
        {Array.from({ length: skeletonCount }).map((_, i) => (
          <PropertyCardSkeleton key={i} />
        ))}
      </div>
    );
  }

  return (
    <div className="fd-grid">
      {items.map((property) => (
        <PropertyCard
          key={property.listingId}
          property={property}
          onOpen={onOpenProperty}
        />
      ))}
      {isLoading && items.length > 0 &&
        Array.from({ length: 3 }).map((_, i) => (
          <PropertyCardSkeleton key={`more-${i}`} />
        ))}
    </div>
  );
}
