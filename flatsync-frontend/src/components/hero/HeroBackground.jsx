export function HeroBackground({ slides, currentIndex, isRunning, prefersReducedMotion }) {
  return (
    <div className="hero__backgrounds" aria-hidden="true">
      {slides.map((slide, index) => {
        const isActive = index === currentIndex;
        const shouldEagerLoad = index <= 1 || isActive || Math.abs(index - currentIndex) <= 1;

        return (
          <div
            key={slide.id}
            className={`hero__bg-layer ${isActive ? 'is-active' : ''}`}
          >
            <img
              src={slide.image}
              alt=""
              loading={shouldEagerLoad ? 'eager' : 'lazy'}
              decoding="async"
              className={`hero__bg-img ${
                isActive && isRunning && !prefersReducedMotion ? 'is-zooming' : ''
              }`}
            />
          </div>
        );
      })}
      <div className="hero__overlay" />
    </div>
  );
}
