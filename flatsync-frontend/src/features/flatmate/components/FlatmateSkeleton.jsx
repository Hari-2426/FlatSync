export function FlatmateCardSkeleton() {
  return (
    <div className="fm-card fm-card--skel" aria-hidden="true">
      <div className="fm-card__top">
        <div className="fm-skel fm-skel--badge" />
        <div className="fm-skel fm-skel--circle-sm" />
      </div>
      <div className="fm-card__identity">
        <div className="fm-skel fm-skel--avatar" />
        <div className="fm-card__id-text">
          <div className="fm-skel fm-skel--line-lg" />
          <div className="fm-skel fm-skel--line-sm" />
          <div className="fm-skel fm-skel--line-md" />
        </div>
      </div>
      <div className="fm-skel fm-skel--metrics" />
      <div className="fm-card__foot">
        <div className="fm-skel fm-skel--line-sm" style={{ width: 90 }} />
        <div className="fm-skel fm-skel--btn" />
      </div>
    </div>
  );
}
