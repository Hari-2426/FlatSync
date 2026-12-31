import { useCallback, useEffect, useRef, useState } from 'react';

function usePrefersReducedMotion() {
  const [prefersReduced, setPrefersReduced] = useState(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return false;
    return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  });

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return undefined;
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
    const handler = (event) => setPrefersReduced(event.matches);
    mq.addEventListener('change', handler);
    return () => mq.removeEventListener('change', handler);
  }, []);

  return prefersReduced;
}

/**
 * Timed automatic slideshow driven by requestAnimationFrame.
 * Automatically pauses when externally blocked (modal, dropdown, popover, hidden tab,
 * or hero scrolled out of view) or when user manually pauses.
 */
export function useSlideshow({
  totalSlides,
  duration = 7000,
  isExternallyPaused = false,
}) {
  const [currentIndex, setCurrentIndex] = useState(0);
  const [isUserPaused, setIsUserPaused] = useState(false);
  const [progress, setProgress] = useState(0);
  const [isTabVisible, setIsTabVisible] = useState(() =>
    typeof document === 'undefined' ? true : !document.hidden
  );

  const prefersReducedMotion = usePrefersReducedMotion();
  const elapsedRef = useRef(0);
  const lastFrameRef = useRef(null);
  const rafRef = useRef(null);

  const isRunning =
    !isUserPaused &&
    !isExternallyPaused &&
    isTabVisible &&
    !prefersReducedMotion;

  useEffect(() => {
    const onVisibilityChange = () => setIsTabVisible(!document.hidden);
    document.addEventListener('visibilitychange', onVisibilityChange);
    return () =>
      document.removeEventListener('visibilitychange', onVisibilityChange);
  }, []);

  const resetTimer = useCallback(() => {
    elapsedRef.current = 0;
    lastFrameRef.current = null;
    setProgress(0);
  }, []);

  const goToSlide = useCallback(
    (index) => {
      const normalized = ((index % totalSlides) + totalSlides) % totalSlides;
      setCurrentIndex(normalized);
      resetTimer();
    },
    [totalSlides, resetTimer]
  );

  const nextSlide = useCallback(() => {
    setCurrentIndex((prev) => (prev + 1) % totalSlides);
    resetTimer();
  }, [totalSlides, resetTimer]);

  const prevSlide = useCallback(() => {
    setCurrentIndex((prev) => (prev - 1 + totalSlides) % totalSlides);
    resetTimer();
  }, [totalSlides, resetTimer]);

  const togglePause = useCallback(() => {
    setIsUserPaused((prev) => {
      const next = !prev;
      if (!next) {
        lastFrameRef.current = null;
      }
      return next;
    });
  }, []);

  const resetToFirst = useCallback(() => {
    setCurrentIndex(0);
    resetTimer();
  }, [resetTimer]);

  useEffect(() => {
    if (!isRunning) {
      lastFrameRef.current = null;
      if (rafRef.current) {
        cancelAnimationFrame(rafRef.current);
        rafRef.current = null;
      }
      return undefined;
    }

    const tick = (timestamp) => {
      if (lastFrameRef.current === null) {
        lastFrameRef.current = timestamp;
      }
      const delta = Math.min(timestamp - lastFrameRef.current, 100);
      lastFrameRef.current = timestamp;

      elapsedRef.current += delta;

      if (elapsedRef.current >= duration) {
        elapsedRef.current = 0;
        setProgress(0);
        setCurrentIndex((prev) => (prev + 1) % totalSlides);
      } else {
        setProgress(elapsedRef.current / duration);
      }

      rafRef.current = requestAnimationFrame(tick);
    };

    rafRef.current = requestAnimationFrame(tick);

    return () => {
      if (rafRef.current) {
        cancelAnimationFrame(rafRef.current);
        rafRef.current = null;
      }
    };
  }, [isRunning, duration, totalSlides]);

  return {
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
  };
}
