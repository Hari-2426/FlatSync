import { ArrowLeft, ArrowRight, Pause, Play } from 'lucide-react';

export function HeroControls({
  slides,
  currentIndex,
  progress,
  isPaused,
  soundEnabled,
  onPrev,
  onNext,
  onSelectSlide,
  onTogglePause,
  onToggleSound,
}) {
  const currentNumber = String(currentIndex + 1).padStart(2, '0');
  const totalNumber = String(slides.length).padStart(2, '0');

  return (
    <div className="hero-controls">
      {/* Left: arrows + counter + clickable segments */}
      <div className="hero-controls__left">
        <div className="hero-controls__arrows">
          <button
            type="button"
            className="hero-controls__circle"
            onClick={onPrev}
            aria-label="Previous slide"
          >
            <ArrowLeft size={16} strokeWidth={1.8} />
          </button>
          <button
            type="button"
            className="hero-controls__circle"
            onClick={onNext}
            aria-label="Next slide"
          >
            <ArrowRight size={16} strokeWidth={1.8} />
          </button>
        </div>

        <div className="hero-controls__counter" aria-live="polite">
          <span className="hero-controls__num">{currentNumber}</span>
          <div className="hero-controls__segments" role="tablist" aria-label="Select slide">
            {slides.map((slide, index) => (
              <button
                key={slide.id}
                type="button"
                role="tab"
                aria-selected={index === currentIndex}
                aria-label={`Go to slide ${slide.number}: ${slide.headingLine1} ${slide.headingLine2}`}
                className={`hero-controls__segment ${index === currentIndex ? 'is-active' : ''} ${
                  index < currentIndex ? 'is-past' : ''
                }`}
                onClick={() => onSelectSlide(index)}
              >
                <span className="hero-controls__segment-bar" />
              </button>
            ))}
          </div>
          <span className="hero-controls__num hero-controls__num--total">{totalNumber}</span>
        </div>
      </div>

      {/* Center: Pause/Play + 7-second progress indicator */}
      <div className="hero-controls__center">
        <button
          type="button"
          className="hero-controls__pause"
          onClick={onTogglePause}
          aria-label={isPaused ? 'Resume slideshow' : 'Pause slideshow'}
        >
          {isPaused ? (
            <Play size={13} fill="currentColor" strokeWidth={1.5} />
          ) : (
            <Pause size={13} fill="currentColor" strokeWidth={1.5} />
          )}
          <span>{isPaused ? 'Play' : 'Pause'}</span>
        </button>
        <div className="hero-controls__timer-track" aria-hidden="true">
          <div
            className="hero-controls__timer-fill"
            style={{ transform: `scaleX(${Math.min(Math.max(progress, 0), 1)})` }}
          />
        </div>
      </div>

      {/* Right: Ambient sound toggle */}
      <div className="hero-controls__right">
        <button
          type="button"
          className={`hero-controls__sound ${soundEnabled ? 'is-on' : ''}`}
          onClick={onToggleSound}
          aria-pressed={soundEnabled}
          aria-label={soundEnabled ? 'Turn ambient sound off' : 'Turn ambient sound on'}
        >
          <span className="hero-controls__waveform" aria-hidden="true">
            <span />
            <span />
            <span />
            <span />
          </span>
          <span>{soundEnabled ? 'Sound on' : 'Sound off'}</span>
        </button>
      </div>
    </div>
  );
}
