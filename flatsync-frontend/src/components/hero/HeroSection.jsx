import { useEffect, useRef, useState } from 'react';
import { ArrowRight, ArrowUpRight, Plus, X } from 'lucide-react';
import { heroSlides, SLIDE_DURATION_MS } from '../../data/heroSlides';
import { useSlideshow } from '../../hooks/useSlideshow';
import { HeroBackground } from './HeroBackground';
import { HeroControls } from './HeroControls';
import './HeroSection.css';

export function HeroSection({
  isExternallyPaused,
  resetSignal,
  onNavigateFeatures,
  onOpenModal,
}) {
  const heroRef = useRef(null);
  const audioRef = useRef(null);
  const [isHeroInView, setIsHeroInView] = useState(true);
  const [isHotspotOpen, setIsHotspotOpen] = useState(false);
  const [soundEnabled, setSoundEnabled] = useState(false);

  // Track when hero leaves viewport so slideshow pauses cleanly
  useEffect(() => {
    const node = heroRef.current;
    if (!node || typeof IntersectionObserver === 'undefined') return undefined;

    const observer = new IntersectionObserver(
      ([entry]) => setIsHeroInView(entry.isIntersecting),
      { threshold: 0.15 }
    );
    observer.observe(node);
    return () => observer.disconnect();
  }, []);

  const {
    currentIndex,
    progress,
    isUserPaused,
    isRunning,
    prefersReducedMotion,
    goToSlide,
    nextSlide,
    prevSlide,
    togglePause,
    resetToFirst,
  } = useSlideshow({
    totalSlides: heroSlides.length,
    duration: SLIDE_DURATION_MS,
    isExternallyPaused: isExternallyPaused || isHotspotOpen || !isHeroInView,
  });

  // Reset to slide 01 when user clicks Home or Back to top
  useEffect(() => {
    if (resetSignal > 0) {
      resetToFirst();
      setIsHotspotOpen(false);
    }
  }, [resetSignal, resetToFirst]);

  // Close hotspot popover when switching to a slide without a hotspot
  const activeSlide = heroSlides[currentIndex];
  useEffect(() => {
    if (!activeSlide.hasHotspot) {
      setIsHotspotOpen(false);
    }
  }, [activeSlide.hasHotspot]);

  // Gentle ambient sound synthesized with Web Audio API (off by default)
  const toggleSound = () => {
    if (!soundEnabled) {
      try {
        const AudioCtx = window.AudioContext || window.webkitAudioContext;
        if (!AudioCtx) return;

        const ctx = new AudioCtx();
        const masterGain = ctx.createGain();
        masterGain.gain.setValueAtTime(0.0001, ctx.currentTime);
        masterGain.gain.exponentialRampToValueAtTime(0.045, ctx.currentTime + 1.2);

        const filter = ctx.createBiquadFilter();
        filter.type = 'lowpass';
        filter.frequency.setValueAtTime(420, ctx.currentTime);

        const freqs = [110, 164.81, 220, 277.18];
        const oscillators = freqs.map((freq, idx) => {
          const osc = ctx.createOscillator();
          osc.type = idx % 2 === 0 ? 'sine' : 'triangle';
          osc.frequency.setValueAtTime(freq, ctx.currentTime);
          const oscGain = ctx.createGain();
          oscGain.gain.setValueAtTime(idx === 0 ? 0.45 : 0.2, ctx.currentTime);
          osc.connect(oscGain);
          oscGain.connect(filter);
          osc.start();
          return osc;
        });

        filter.connect(masterGain);
        masterGain.connect(ctx.destination);

        audioRef.current = { ctx, masterGain, oscillators };
        setSoundEnabled(true);
      } catch {
        setSoundEnabled(false);
      }
    } else {
      cleanupAudio();
      setSoundEnabled(false);
    }
  };

  const cleanupAudio = () => {
    const audio = audioRef.current;
    if (!audio) return;
    try {
      const now = audio.ctx.currentTime;
      audio.masterGain.gain.cancelScheduledValues(now);
      audio.masterGain.gain.setValueAtTime(Math.max(audio.masterGain.gain.value, 0.0001), now);
      audio.masterGain.gain.exponentialRampToValueAtTime(0.0001, now + 0.35);
      setTimeout(() => {
        audio.oscillators.forEach((osc) => {
          try {
            osc.stop();
          } catch {
            // Already stopped
          }
        });
        audio.ctx.close().catch(() => {});
      }, 420);
    } catch {
      // Ignore cleanup errors
    }
    audioRef.current = null;
  };

  useEffect(() => () => cleanupAudio(), []);

  const handlePrimaryAction = (action) => {
    setIsHotspotOpen(false);
    switch (action) {
      case 'scroll-features':
        onNavigateFeatures();
        break;
      case 'open-flats':
        onOpenModal('flats');
        break;
      case 'open-flatmates':
        onOpenModal('flatmates');
        break;
      case 'open-manage':
        onOpenModal('manage');
        break;
      case 'open-get-started':
        onOpenModal('get-started');
        break;
      default:
        onNavigateFeatures();
    }
  };

  return (
    <section
      id="hero"
      ref={heroRef}
      className="hero"
      aria-label="FlatSync showcase"
    >
      {/* Background photographic slideshow */}
      <HeroBackground
        slides={heroSlides}
        currentIndex={currentIndex}
        isRunning={isRunning}
        prefersReducedMotion={prefersReducedMotion}
      />

      {/* Left-aligned editorial slide content */}
      <div className="hero__content-wrap">
        <div key={activeSlide.id} className="hero__content">
          <p className="hero__eyebrow hero-animate hero-animate--0">
            <span className="hero__eyebrow-line" aria-hidden="true" />
            <span>{activeSlide.category}</span>
          </p>

          <h1
            className={`hero__title hero-animate hero-animate--1 ${
              activeSlide.isFirst ? 'hero__title--first' : ''
            } ${activeSlide.compactHeading ? 'hero__title--compact' : ''}`}
          >
            <span className="hero__title-line">{activeSlide.headingLine1}</span>
            <span className="hero__title-line hero__title-line--accent">
              {activeSlide.headingLine2}
            </span>
          </h1>

          <p className="hero__description hero-animate hero-animate--2">
            {activeSlide.description}
          </p>

          <div className="hero__actions hero-animate hero-animate--3">
            <button
              type="button"
              className="fs-btn fs-btn--primary hero__cta-btn"
              onClick={() => handlePrimaryAction(activeSlide.action)}
            >
              <span>{activeSlide.ctaLabel}</span>
              <ArrowRight size={17} strokeWidth={2} />
            </button>
          </div>
        </div>
      </div>

      {/* Interactive Apartment Hotspot (Slides 01–03, desktop/tablet) */}
      {activeSlide.hasHotspot && (
        <div className="hero-hotspot">
          <button
            type="button"
            className={`hero-hotspot__btn ${isHotspotOpen ? 'is-open' : ''}`}
            aria-expanded={isHotspotOpen}
            aria-label="Inspect Madhapur 2 BHK apartment details"
            onClick={() => setIsHotspotOpen((prev) => !prev)}
          >
            {isHotspotOpen ? <X size={18} strokeWidth={2} /> : <Plus size={19} strokeWidth={2} />}
          </button>

          {isHotspotOpen && (
            <div className="hero-hotspot__popover" role="dialog" aria-label="Apartment details">
              <div className="hero-hotspot__meta">
                <p className="hero-hotspot__title">Madhapur · 2 BHK</p>
                <p className="hero-hotspot__price">₹14,000 / month · Furnished</p>
              </div>
              <button
                type="button"
                className="hero-hotspot__link"
                onClick={() => {
                  setIsHotspotOpen(false);
                  onOpenModal('flats');
                }}
              >
                <span>See sample flats</span>
                <ArrowUpRight size={14} strokeWidth={2.2} />
              </button>
            </div>
          )}
        </div>
      )}

      {/* Bottom slideshow controls */}
      <HeroControls
        slides={heroSlides}
        currentIndex={currentIndex}
        progress={progress}
        isPaused={isUserPaused || isHotspotOpen || isExternallyPaused || !isHeroInView}
        soundEnabled={soundEnabled}
        onPrev={prevSlide}
        onNext={nextSlide}
        onSelectSlide={goToSlide}
        onTogglePause={togglePause}
        onToggleSound={toggleSound}
      />
    </section>
  );
}
