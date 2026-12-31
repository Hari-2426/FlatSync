import { Skeleton } from '../../../components/ui/Skeleton';

export function PropertyCardSkeleton() {
  return (
    <div className="fd-card fd-card--skeleton" aria-hidden="true">
      <div className="fd-card__media">
        <Skeleton width="100%" height="100%" radius="0px" />
      </div>
      <div className="fd-card__body" style={{ gap: 10 }}>
        <Skeleton width="78%" height={20} radius="6px" />
        <Skeleton width="52%" height={14} radius="6px" />
        <Skeleton width="86%" height={14} radius="6px" />
        <div className="fd-card__footer" style={{ marginTop: 6 }}>
          <Skeleton width="48%" height={22} radius="6px" />
        </div>
      </div>
    </div>
  );
}
